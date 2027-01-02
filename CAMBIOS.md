## WORLD-01: mundo propio «Lugunica» (1-ene-2027): SIN COMPILAR NI PROBAR
- Preset nuevo con geografía, ríos, lagos, montañas, caminos, puentes y construcciones en posiciones fijas. Los mundos existentes no cambian. Ver `docs/world-01/`.

## Huidas: animación al correr y huida del árbol como la de Petelgeuse (1-ene-2027): SIN COMPILAR NI PROBAR
- El personaje ya no va rígido al correr: la animación de las piernas se actualiza a mano.
- La huida del Árbol de Flugel ahora es una persecución cinematográfica (`leviathan/TreeEscape`, reutiliza `ChaseClient`): carrera automática alejándose del tronco, cámara delante, troncos que caen y QTE con esquiva visible. Reemplaza los avisos sueltos anteriores.
- Si la huida se cancela sin aviso, el cliente suelta la cámara a los 4 s.

## Ballena Blanca: cinemáticas nuevas al estilo de Petelgeuse y ramas con QTE (31-dic-2026): SIN COMPILAR NI PROBAR
- Rehechas: aparición, retirada y clones, golpe al ojo, herida, tragada, expulsión, núcleo (aparición y corte), llegada al árbol y resonancia. Pocas tomas largas y cercanas, fundidas entre sí, con ángulo bajo, cámara en mano y franjas. Duraciones y anclas sin cambios.
- Todas las escenas de la Ballena usan el motor de cámara de Petelgeuse, sin jugadores en pantalla. Recorrido interior, válvulas, clones en holograma y caída del árbol conservan su encuadre.
- Ya no se les aplica el retoque «trailer» (`SceneStyle`). Se quitó `/zerocine ballena`. Las escenas de la historia no cambian.
- Huida del árbol: caen ramas y hay un QTE (saltar, izquierda, derecha, agacharse) sin perder el control. Fallar quita vida, nunca mata.
- El giro de vista al llegar los clones (sin quitar el control) no cambia. La barra de la Ballena no se tocó.
- Sin verificar: encuadres en el juego (ballena dentro de cuadro, cámara contra bloques) y las pruebas de `tools/` de las escenas.

## Encargos de la mansión y la capital, y decisiones con efecto (1-ene-2027): SIN COMPILAR NI PROBAR
- `npc/Errands`: Rem (8 troncos), Ram (5 flores), Beatrice (6 papeles), panadera (6 de trigo) y aguador (4 de carbón). Se aceptan o rechazan; Return by Death los devuelve con el inventario. Los vecinos del barrio ahora están durante toda la capital.
- Pelea con Elsa según lo elegido: avisar a Felt da más tiempo para esquivar; ofrecerle algo mejor la hace intervenir; ayudar a «Satella» sin pedir nada da una curación; pedir un trato la hace inmovilizar a Elsa en la fase 3.
- Presentación en la mansión: duplica la recompensa de Ram (franco) o de Rem (cortés).
- Promesa a Serah: manzanas doradas o escudo.

## Estilo nuevo aprobado: lobo cornudo, Guiltylowe, Orthrus y Snow Blight (sin probar en el juego)
- `tools/art/beast_alex.py`: modelos hechos a mano con piezas inclinadas, láminas dentadas de pelaje y pixel art de 1 px por unidad. Mismos huesos, así que las animaciones no cambian.
- Referencia pedida: el estilo de Alex's Mobs (no se copió nada). Faltan rehacer las otras 19 criaturas.
- Los cuadrúpedos tienen el tronco más largo (`beast_alex.lengthen`), salvo sapo, tortuga y Benescy.

## Arcos 1 a 4: decisiones, pistas, encargos y minijefe Elsa (1-ene-2027): SIN COMPILAR NI PROBAR
- Elecciones en las escenas (`npc/Choices`): llegada a la mansión, Emilia, Felt, la cena, promesa a Serah. Cambian frases posteriores. Las reacciones del primer día se comentan al final del Arco 1.
- Bucle de la mansión: hay que elegir la coartada ante Roswaal; dos respuestas terminan en muerte. Hablar con Rem, Ram y Roswaal da pistas.
- «Lo que sabes» (tecla J): pistas que Return by Death no borra (`npc/Clues`).
- Elsa (`npc/ElsaFight`): barra de jefe, tres fases, estocada, barrido, salto y cuchillas anunciados en el piso, apertura para golpear (12 golpes). Reinhard llega al lograrlo o a los 3 minutos.
- Pueblo Mathers: charla y tres encargos (carbón, flores, troncos).
- Arco 4: cuatro lugares de las ruinas que se pueden investigar.
- El Arco 5 no se tocó.
- Sin verificar: golpes sobre un personaje invulnerable, partículas y movimiento de Elsa dentro de la taberna.

## Emilia se presenta como Satella (1-ene-2027): SIN COMPILAR NI PROBAR
- En la capital da el nombre «Satella» y así figura en los subtítulos. En el paseo por la mansión aclara que se llama Emilia.

## Acabado de los modelos de mabestias (sin probar en el juego)
- `tools/art/beast_detail.py`: volúmenes redondeados, cuernos y garras curvos, mechones, cejas, melenas, crestas y texturas a 3 px por unidad (UV por cara).
- Vista previa propia: `tools/art/preview_beasts.py` (no es el juego).

## Bestiario, lote 2: criaturas chicas y de bosque (sin compilar ni probar en el juego)
- Ratón de un cuerno (huye), Possum (se infla y suelta aire), Benescy (se hincha y explota sin romper bloques), Oso cortesano/Oiranguma (camuflaje), Abonsconda (dos cabezas, emboscada), Ave del infortunio (vuelo corto y alarma).
- El comportamiento sale de `BeastKind.Temper`; los datos (botín, ítems, recetas, textos, fichas) de `tools/art/gen_beast_data.py`.
- Canon: Oiranguma según otakumode (Demon Beasts 2). Possum, Benescy, Abonsconda, Ave del infortunio y ratón: comportamiento según el pedido, sin fuente verificada.
- El analizador ahora ve las fichas generadas y las de la fauna (ya no da falsos avisos).

## Bestiario, lote 1: Guiltylowe, Orthrus y Snow Blight (sin compilar ni probar en el juego)
- `mabeast/Beast`, `BeastKind`, `BeastService` y `client/mabeast/BeastClient`: modelos GeckoLib propios con ojos brillantes, animaciones y sonidos sintetizados (`tools/art/gen_beast_models.py`, `gen_beast_sounds.py`).
- Guiltylowe: emboscada (acecha si no lo miras, salta, muerde y se retira). Bosque oscuro y taiga antigua.
- Orthrus: persecución; alterna las dos cabezas y un zarpazo. Taiga nevada y arboleda.
- Snow Blight: territorial; advierte, golpea y lanza nieve esquivable. Regiones nevadas. No pone ni rompe bloques.
- Rasgos canónicos (apariencia): otakumode.com/otapedia (Demon Beasts 2). Diferencias: el prompt pedía cuerpo equino para Guiltylowe y la fuente dice de cabra (se usó cabra); el Orthrus canónico mide unos 4 m y acá mide unos 3 bloques. Números y tácticas son originales del mod.
- Botín y recetas: colmillo (8 flechas), cuerno (9 harinas de hueso), piel (4 cueros). Fichas en la Enciclopedia.
- Arreglo: las 6 tablas de botín de la fauna usaban `looting_enchant`, que no existe en 1.21; ahora `enchanted_count_increase`.
- Return by Death: cada bestia guarda su punto de origen (`RewindAware`).

## Cinemáticas protegidas y sin invulnerabilidad al reaparecer (31-dic-2026): SIN COMPILAR NI PROBAR
- `cinematic/SceneShield`: durante las cinemáticas con cámara y los diálogos de la historia las criaturas no hacen daño, y los monstruos comunes a 24 bloques desaparecen.
- Corregido: tras Return by Death quedaban hasta 20 s de invulnerabilidad cuando el control volvía antes de terminar la restauración. Ahora se puede recibir daño apenas vuelve el control.
- No cubre las cinemáticas que solo existen en el cliente.

## Revisión del sistema de diálogos (31-dic-2026): SIN COMPILAR NI PROBAR
- Presentaciones: los cinco vecinos principales ya no dicen su nombre solos; primero se reacciona a su saludo y después se pregunta. Los del pueblo Mathers también se presentan antes de ofrecer su tema. Hasta entonces se los ve por su oficio (cartel, subtítulos y panel de misiones).
- El trabajo se ofrece con contexto: Alden después de dar techo; los demás después de contar a qué se dedican.
- Colores de las opciones según su función: amarillo (historia principal), celeste (encargo secundario), blanco (charla). `Story.kind`.
- Ritmo: frases más cortas en pantalla, sin pausa larga tras hablar el jugador, clic derecho para pasar. Las escenas de la mansión, capital, Arcos 4 y 5 y la reunión ya no usan 4 s fijos por frase.
- Movimiento bloqueado durante la charla (`dialogue/TalkPayload`): agacharse la corta; también se corta si atacan al jugador, suena la alarma o el vecino desaparece. Caduca solo a los 2 s sin aviso del servidor.
- Coherencia: comentarios tras caer la Mabeastia, personajes de la mansión y la capital responden fuera de su turno, desconocidos sin nombre en los subtítulos, pistas para llegar de un vecino al siguiente.
- Pendiente: la conversación de Echidna y las frases de combate no se tocaron.

## Petelgeuse: huida de la cueva y final con el Evangelio (31-dic-2026): SIN COMPILAR NI PROBAR
- Al agotar la vida en la fase III la cueva se derrumba y la araña persigue a los participantes de la arena a la boca, por los túneles reales de la cueva (unos 45 s).
- QTE con las teclas normales (saltar, izquierda, derecha, agacharse) para esquivar rocas. Cada fallo quita vida (nunca mata) y acerca a la araña; al tercero los atrapa y la huida se repite.
- En la salida: sacar su Evangelio, prenderle fuego y lanzárselo a la cara (tres QTE; si se falla, se repite el paso). No muere: se retira derribado a la arena.
- Si el jefe se invocó fuera de la cueva, no hay persecución: solo el lanzamiento en el lugar.
- Reemplaza la cinemática final anterior. Se puede interrumpir con Return by Death o `/zeropetel reiniciar`. Durante la huida no se corta saltando.
- Archivos: `petelgeuse/Escape`, `ChasePath`, `ChasePackets`, `client/petelgeuse/ChaseClient`; `DirectorClient.playInteractive`.
- Sin verificar: movimiento del jugador por el recorrido (posibles tirones), cámara en las curvas, y la araña atraviesa paredes en los túneles estrechos.
- Prueba: `/zeropetel huida` durante la pelea.

## Revisión general de la campaña (31-dic-2026): SIN COMPILAR NI PROBAR
- Punto de regreso fijado al cerrar el día en la mansión, al llegar a la mansión en el Arco 3 y al terminar los Arcos 3 y 4: morir ya no devuelve al tramo anterior.
- Arco 5: el combate es en el propio Gran Árbol (así está armado el mod); se quitó el viaje a otras llanuras. Si la Ballena ya cayó, la historia avanza sola.
- Serah trata de usted en los Arcos 4 y 5, como en el Arco 1. Emilia avisa si se le pide salir de noche.

## Arcos 4 y 5: las cenizas, el Gran Árbol y la Ballena (31-dic-2026): SIN COMPILAR NI PROBAR
- `npc/AshesArc` (etapas 73 a 80): reencuentro con Serah, campamento, cuaderno de Maelis, ruinas, medallón, nota y decisión. Serah sigue al jugador.
- `npc/LifausArc` (etapas 80 a 86): viaje al Gran Árbol (en las Llanuras de Lifaus), silueta, tres pistas y combate con la Ballena Blanca que ya existía. Return by Death vuelve antes del combate.
- PROPUESTA (no confirmado en el guion): las ruinas del oeste hacen de «cabaña de investigación»; todos los diálogos salvo las frases textuales del guion; las escenas del Arco 5 y el orden árbol y después Ballena.
- No se revela quién atacó, quién es el visitante ni qué guarda el árbol. No modifica bloques.
- Pendiente: misiones secundarias y eventos espontáneos del viaje; capítulos finales de los Arcos 1 y 2.
- Pruebas: `/zeronpc arco4` y `/zeronpc arco5`.

## Serah: sin coleta ni capa (31-dic-2026): SIN COMPILAR NI PROBAR
- Se quitaron la melena trasera y la capa, con sus animaciones. El pelo de la cabeza sigue igual.

## Serah: cara y pelo nuevos en 3D (30-dic-2026): SIN COMPILAR NI PROBAR
- Cabeza y pelo copiados de `tools/npc/skin_serah_cabeza.png` (aportada por el usuario): misma forma y colores, en relieve.
- Conserva uniforme, lanza y animaciones. Generador: `serah()` en `tools/npc/generar_npcs.py`.

## Crash al invocar el carruaje o abrir un mundo con fauna (sin probar en el juego)
- El merge `071e8ca` había borrado `FaunaService` y `FaunaClient` de `fabric.mod.json`: el carruaje quedaba sin modelo y el juego se cerraba al dibujarlo. Entradas restauradas.
- El analizador ahora avisa si un inicializador no figura en `fabric.mod.json`.

## Pantalla negra al entrar (sin probar en el juego)
- El modelo de las armaduras 3D creaba la parte `hat` suelta en vez de dentro de `head`; al cargar fallaba ("Can't find part hat") y Minecraft quedaba en negro.

## Ram y Rem: vuelven los modelos del mod amigo (30-dic-2026): SIN COMPILAR NI PROBAR
- Geometría y textura originales, sin las piezas agregadas después.

## Arco 3, parte F: el regreso a Valdoria (30-dic-2026): SIN COMPILAR NI PROBAR
- `npc/ValdoriaRuin`: **destrucción real** del pueblo (aprobada por el usuario), humo, fogatas, cinemática, Return by Death a la entrada y cierre del Arco 3 (etapas 70 a 72).
- Solo se rompe lo que puso Valdoria y sigue igual; quedan lo construido por el jugador y los contenedores. Fogatas en vez de fuego para que no se queme el bosque.
- Los vecinos desaparecen (según el guion, mueren todos menos Serah, que vuelve en el Arco 4). En multijugador afecta a todo el mundo.
- Pruebas: `/zeronpc ruina` y acercarse; `/zeronpc restaurar` reconstruye lo cargado. Los diálogos son propuestos.

## Rom (30-dic-2026): SIN COMPILAR NI PROBAR
- `/summon mzcheckpoint:rom`: gigante encorvado de unos 2,8 bloques, con chaleco, cadena, faja, cejas, patillas y púas en 3D.
- Hoja nueva (piel sin verde), puños con palma, dedos y pulgar, hombros corregidos y cadena de eslabones.
- Texturas recortadas de `tools/npc/rom_sheet.png` (aportada por el usuario). Generador: `tools/npc/rom.py`.

## Limpieza de bloques flotantes reactivada y ampliada (30-dic-2026): SIN COMPILAR NI PROBAR
- `worldgen/FloatingSweep` vuelve a quitar árboles cortados y pedazos sueltos, no solo hojas. Borra un grupo únicamente si es todo natural, chico y no toca construcciones, bloques con datos, bloques del mod ni líquidos.
- El interior de cada plantilla queda protegido; se limpia su borde (8 columnas) y alrededor. Santuario, cueva y zonas protegidas no se tocan en automático.
- Automático solo en chunks nuevos; los pendientes se guardan en `mzcheckpoint/limpieza.txt`. Para lo ya generado: `/rezero limpiar [radio]`, `confirmar` y `deshacer` (deshacer solo hasta cerrar el mundo).
- El Nether no se revisa.

## Armaduras 3D: copian la pose del personaje (sin compilar ni probar)
- Vuelven los modelos 3D de doncella, Emilia y Reinhard. Como se veían duros al caminar o correr, `OutfitModel` ahora copia la pose del modelo del personaje y no dibuja la armadura de un miembro perdido.

## Panel de misiones y guía (30-dic-2026): SIN COMPILAR NI PROBAR
- Arriba a la izquierda siempre se ve la misión seguida: qué hacer, distancia y flecha; un rombo marca el lugar en el mundo.
- Tecla **J** (se cambia en Controles): lista de la principal y las secundarias; al tocar una, se sigue esa.
- Servidor: `npc/Quests` y `npc/QuestPayload`; cliente: `client/QuestClient`. Solo lee el progreso.

## Petelgeuse: pelea más épica (30-dic-2026): SIN COMPILAR NI PROBAR
- Lluvia de las siete manos (fases I y II): primera a los 25 s de fase, luego cada 35 s; después queda expuesto.
- Contraataque: golpear una mano en los últimos 0,6 s de su preparación lo arrastra hasta vos y lo deja expuesto.
- Dedos (fase II): tras quedar expuesto salta a un Dedo vivo y recupera algo de vida; sin Dedos tarda más en reponerse.
- Rocas: más seguidas, dos en la fase II, con polvo en el suelo.
- Ambiente: niebla violeta en II y III, luces que fallan y temblor de polvo y sonido con la araña.
- Return by Death: si volviste peleando contra él, lo comenta, adelanta la lluvia y a veces invierte el lado de sus ataques.
  Se recuerda mientras el servidor siga abierto.

## Arco 3, parte A: la capital (30-dic-2026): SIN COMPILAR NI PROBAR
- `npc/CapitalArc`: llegada por la entrada sur, Emilia y Felt, búsqueda, tres intentos, pelea con Elsa (aguantar 45 s) y rescate de Reinhard; sigue en la mansión. Rom está en la taberna (sin diálogo; usa su skin provisoria).
- La taberna de Rom es la casa del techo roto de los barrios bajos, señalada por el usuario. La casa de Felt (casita contigua), la guardia y la entrada son elecciones propuestas.
- Los diálogos son propuestos. Para probar: `/zeronpc capital` (operador), en supervivencia o aventura.
- **Revisar en el juego:** posiciones, que Elsa pueda moverse dentro de la taberna y el regreso tras cada muerte.

## Petelgeuse: brazos en curva desde la espalda (30-dic-2026): SIN COMPILAR NI PROBAR
- Los brazos de las Manos Invisibles salen hacia atrás y rodean al jefe (tipo Doc Ock).
- Fuera de los golpes las manos no se meten en su cuerpo.
- Solo se puede apuntar a una mano mientras prepara o recupera un golpe, así no tapa los golpes al jefe.

## Personajes en 3D: Ram, Rem, Felt, Elsa y Echidna (30-dic-2026): SIN COMPILAR NI PROBAR
- Ram y Rem: modelos anteriores (mod amigo) reemplazados por skins del usuario con piezas 3D.
- Felt: skin nueva en 3D y más baja (escala 0,62). Elsa: personaje nuevo (`/summon mzcheckpoint:elsa`), sin diálogo ni IA propia.
- Echidna: silueta más delgada. Pecho más grande en Echidna y Elsa (adultas).
- Generadores: `tools/npc/skins_3d.py` y `tools/npc/chicas_3d.py`.
## Culto de la Bruja: complejos grandes (30-dic-2026): SIN COMPILAR, SIN PROBAR, SIN COMMIT
Respaldo previo en `/home/claude/respaldo_culto_2026-12-30/` (SiteDef, SiteBuilder, ExploreService, PlacementService, CultService, index.json y los .md).
- **Auditoría**: los sitios del Culto existentes (campamento ~15x15, reunión ~17x17, bodega ~19x14, archivo ~25x19) se CONSERVAN sin cambios como puntos de encuentro pequeños. No se quitó nada de `cult/`.
- **6 complejos nuevos** (sitios de exploración en `explore/sites/culto_*.json`, ids añadidos a `explore/index.json`): `culto_atalaya_ceniza` (36x28, avanzada), `culto_peaje_camino` (45x33, avanzada), `culto_convento_silencio` (64x57, secundario), `culto_cantera_hundida` (75x79, enterrado), `culto_fortaleza_velos` (122x95, principal, 2 niveles), `culto_catacumbas_ojo` (145x128, enterrado, principal). Cada uno con historia, documentos contradictorios, secretos (>=2 pistas), eventos, cofres, recompensas con objetos canónicos del Culto y hilos entre sitios.
- **Generador**: `tools/exploracion/culto_lib.py`, `culto_sitios_1/2/3.py`, `culto_complejos.py` (ejecutar desde `src/main/resources/data/mzcheckpoint/explore`). Verifica conectividad, paredes, pasos de escalera, pistas/secretos y volumen. `planos.py` ajustado (escala adaptable, rombos de seguidores, cofres). Planos en `docs/exploracion/planos/culto_*.png`.
- `SiteDef`: criaturas del Culto (`cultist`, `cultist_adept`, `cultist_leader`, `cultist_champion`) con `activity` (`guard|read|meet|warm|wander`) y `look`; lista `chests` (`pos`, `facing`, `tier` 1..3).
- `SiteBuilder`: modificadores `@top/@x/@z`; comprobación estricta por chunk y rechazo si hay un sitio del Culto cerca (`CultService.nearSite`); protección Valdoria/Cueva solo si ya fueron elegidas (`cached()`); orden de construcción con excavación al final; cofres con botín (`CultService.stockChest`); pozo de entrada por la fila norte.
- `ExploreService`: los seguidores aparecen al acercarse un jugador (30 bloques) vía `CultService.spawnAtPost`, sin duplicar.
- `PlacementService`: distancia al centro del sitio, `occupied()` registrado como exclusión del Culto (los campamentos no se generan encima), búsqueda ampliada (112, paso 16, 10 pruebas) para sitios >80, y chunks sin cargar mantienen RESERVED (reintenta, no bloquea).
- No se tocaron Santuario, regiones, Priestella, Ballena, Garden, cinemáticas ni diálogos.
- (Seguimiento, SIN COMPILAR NI PROBAR) Enciclopedia: 6 entradas `history/culto_*` en `EncyclopediaCatalog` y `EncyclopediaSheets` (solo añadidas); se descubren al leer el primer documento de cada sitio o al recibir una recompensa (`culto_complejos.py` rellena `encyclopedia`). `planos.py`: las etiquetas de sala se recortan al ancho de la sala y llevan contorno. Vínculo con Od Lagna y misiones NO hecho: el canon de Od Lagna no se menciona en ningún documento de los sitios y no quise inventar uno.
- **Riesgos sin verificar**: ninguna API nueva se compiló (`getValue(Identifier)`, `Heightmap.Types.MOTION_BLOCKING_NO_LEAVES`, `HALF/SLAB_TYPE/AXIS`, firmas de `CultService`); construir 300k+ bloques en un tick puede dar lag; el terreno se mide con 9 muestras (cimientos de 6); BLOCKED es definitivo; instancias repetidas comparten pistas por id de sitio; los seguidores pueden reaparecer tras reinicio o Return by Death (memoria solo en RAM); sin entradas de enciclopedia ni vínculo con Od Lagna/misiones.

## Exploración: colocación por tipo de mundo (29-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo `explore/PlacementService` + `PlacementStore`: modo MANUAL en REZERO MAP, presets del mod y Priestella (solo ubicaciones definidas por un administrador: `construir`, `reservar`, `exploracion_ubicaciones.properties`); modo AUTOMÁTICO en mundos normales (únicos reservados con la semilla, repetibles en celdas con baja probabilidad).
- Estados RESERVED / BUILT / BLOCKED + "descubierto", persistidos en `<mundo>/mzcheckpoint/exploracion_colocacion.properties`. Ante la duda se cancela; un sitio construido no se modifica.
- `SiteBuilder`: modo estricto (bloques con datos, chunks habitados), cimientos, pozo con escalera para sitios enterrados, paletas por instancia. `SiteDef`: bloque `placement`. Los 5 sitios lo declaran (`tools/exploracion/agregar_colocacion.py`).
- `ExploreService`: las anclas se indexan por instancia (`sitio` o `sitio#x_z`); comandos nuevos `/zeroexplorar reservar` y `colocacion`; `fabric.mod.json` no cambia (se registra desde `ExploreService`).
- No se tocaron Santuario, regiones, Priestella, Ballena, Garden ni cinemáticas. Detalle: `EXPLORACION.md` §9.

## Rem, Ram, Emilia y Echidna en 3D (29-dic-2026): SIN COMPILAR NI PROBAR
- Volumen sobre sus modelos actuales: pelo, flequillo, adornos, mangas, calzado; lazo y cofia (Rem y Ram), flor (Emilia), falda, mariposa y forma del pecho (Echidna; Rem, Ram y Emilia ya la tenían). Generado por `tools/npc/chicas_3d.py`; las texturas originales no se modifican.
- La falda de Echidna se oculta cuando está sentada.

## Roswaal en 3D (29-dic-2026): SIN COMPILAR NI PROBAR
- Pelo largo, cuello alto, chorrera, hombreras, puños, faldones del abrigo y botas con volumen sobre su skin (`tools/npc/roswaal_3d.py` genera `npc_roswaal_3d.png` y `RoswaalLayout.java`). La skin original no se modifica; si se cambia, hay que volver a correr el script.
- Los faldones pueden atravesarse un poco con las piernas al caminar.

## Petelgeuse: skin nueva con una variante por fase (29-dic-2026): SIN COMPILAR NI PROBAR
- Modelo humano con capa exterior completa; piel propia en fase II; cabeza y torso de la araña con la skin. Detalle en `PETELGEUSE.md`.

## Felt: entidad preparada, más baja (29-dic-2026): SIN COMPILAR NI PROBAR
- `mzcheckpoint:felt` (solo con `/summon`), a escala 0,75 y con la distribución de skin de brazos finos.
- Su skin llegó el 30-dic-2026 (ver la entrada de arriba; ahora escala 0,62).

## Arco 1, capítulos 1 y 2 (28-dic-2026): SIN COMPILAR NI PROBAR
- `npc/Story`: etapa de la historia por jugador (`historia.<uuid>` en `npc.properties`); retrocede con Return by Death.
- Capítulo 1: al decirle a Alden que no tienes dónde dormir, te ofrece habitación y comida a cambio de trabajo, con la escena «Un lugar donde quedarse».
- Capítulo 2: con las mesas limpias, Alden manda «Comida para Daren» (pan con ese nombre; si se pierde, da otro). Daren muestra el taller y propone enseñar.
- Pendiente: dormir en la habitación y aprender tareas en la forja todavía no son jugables; capítulos 3 a 6.

## Arco 3, partes B a E: la mansión (29-dic-2026): SIN COMPILAR NI PROBAR
- `npc/MathersArc3`: despertar, biblioteca de Beatrice, jardín, tareas, Ram, segunda visita, cena, charla nocturna y salida al pueblo.
- Beatrice usa el modelo que ya existía; Emilia, Rem y Ram, los suyos. La biblioteca es el pabellón este.
- Los diálogos que no están en el guion son propuestos. La frase de Roswaal es la aprobada.
- **Solo se entra con `/zeronpc arco3`** (operador): falta la parte A (la capital), que es la que llevaría hasta aquí.
- Falta la parte F (Valdoria destruida).

## Arco 2, capítulos 3 a 7: la mansión y los tres reinicios (29-dic-2026): SIN COMPILAR NI PROBAR
- `npc/MathersLoop`: día en la mansión (té, libro, preguntas), invitación nocturna y muerte; puerta (Rem); huida (Ram, al alejarse 170 bloques); comerciante y despedida.
- El punto de regreso queda en la habitación la mañana del capítulo 3 y no se guardan otros puntos hasta terminar el arco. Las muertes no muestran detalles.
- El capítulo 3 no estaba detallado en el guion: las tareas y diálogos son propuestos. Las líneas de las muertes también.
- No ocurre en creativo, espectador ni extremo.
- **Revisar en el juego (importante):** que el regreso devuelva a la habitación y que, tras cerrar y abrir el mundo a mitad del arco, siga habiendo punto de regreso.

## Arco 2, capítulo 2: «La residencia Mathers» (29-dic-2026): SIN COMPILAR NI PROBAR
- `npc/MathersMansion`: llegada, puerta (Rem y Ram), despacho de Roswaal, habitación, charlas con las hermanas y Roswaal observando.
- Los tres se colocan solos en la mansión; clic derecho para hablar. Los traslados al despacho y a la habitación son con fundido.
- Despacho: sala central este del tercer piso. Habitación: pabellón oeste. Se pueden cambiar.
- Los diálogos que no figuran en el guion son propuestos. Para probar: `/zeronpc mansion` (operador).
- **Revisar en el juego:** posiciones, que la habitación permita bajar a la entrada y que el personaje quede bien tras cada traslado.

## Arco 2, capítulo 1: «Un día más en el pueblo» (29-dic-2026): SIN COMPILAR NI PROBAR
- Pueblo del territorio Mathers (dentro de la región): 7 vecinos sin nombre propio, con modelos originales.
- Llegada, pregunta por la maldición, mañana, provisiones a tres casas, rumores sobre Roswaal, ovejas perdidas, cena y partida. Cuatro cinemáticas.
- Empieza al acercarse a la plaza con el Arco 1 terminado. Para probar: `/zeronpc arco2` (operador).
- `mzcheckpoint:roswaal` usa la skin aportada por el usuario (brazos finos).
- **Revisar en el juego:** los puestos de los vecinos (medidos sobre la estructura, no vistos en el juego), la subida hasta la pastora, que las ovejas sigan al jugador y que la mansión se vea en la última toma según la distancia de dibujado.
- Rem, Ram y Roswaal aparecen recién en el capítulo 2.

## Roswaal: entidad preparada para una skin propia (29-dic-2026): SIN COMPILAR NI PROBAR
- `mzcheckpoint:roswaal` (solo con `/summon`), con la distribución estándar de skin 64x64.
- La skin es la que aportó el usuario (`textures/entity/npc_roswaal.png`).

## Arco 1, capítulo 3 (28-dic-2026): SIN COMPILAR NI PROBAR
- Con el capítulo 2 hecho, Alden te manda a la casa de Liria con «Suministros para Liria» (un frasco; si se pierde, da otro).
- Liria pide tres flores pequeñas (etiqueta `small_flowers`) y ordenar dos remedios desde el menú; al terminar entrega «Remedio de Liria» (botella de miel) y sube su confianza.
- **Decisiones aprobadas:** Alden es quien envía con Liria. En el Arco 3 mueren todos los habitantes secundarios; Serah es la única sobreviviente (guion). El Arco 3 todavía no está implementado.

## Arco 1, capítulos 4 a 6 (28-dic-2026): SIN COMPILAR NI PROBAR
- Capítulo 4: Serah advierte sobre los caminos; ronda opcional (90 s a su lado, sube su confianza).
- Capítulo 5: ordenar dos piezas en la biblioteca y consultar el libro sobre la memoria (el del reino es opcional). No revela nada del protagonista.
- Capítulo 6: Alden invita a la reunión; los vecinos (no los viajeros) van a la plaza, con cámara y charla entre los cinco (`npc/StoryEvents`).
- **Pendiente de decisión** antes de la amenaza de la Mabeastia: final del Arco 1, cuántas muertes tiene y cómo es la criatura.

## Arco 1, la amenaza y el cierre (28-dic-2026): SIN COMPILAR NI PROBAR
- **Aprobado:** cierre propuesto por el guion, sin muertes obligatorias y criatura de corteza y hueso.
- Serah avisa del rastro → huellas en el camino del oeste (partículas) → Maelis no reconoce la especie → Daren pide 8 troncos y entrega 6 «Brea de Daren» → combate.
- `mabeast/BarkBeast` (modelo generado por `tools/npc/generar_bestia.py`): la corteza reduce el daño al 10 %; fuego o brea la abren 12 s. No rompe bloques ni aparece sola.
- `npc/ThreatFight`: checkpoint antes del combate, escena de aparición, vecinos a resguardo, guardia al frente. Si mueres o te alejas, se reinicia.
- Al vencer, Alden te ofrece quedarte: «Arco 1 completado». La reconstrucción es solo narrada.
- **Revisar en el juego:** el punto del combate (x -80, z 6 respecto de la plaza) puede tener árboles que traben a la bestia.

## Serah y mansión (29-dic-2026)
- Modelo nuevo de Serah (rubia de trenza larga, marfil y naranja), diseño propio. SIN PROBAR en juego.
- `MANSION_MATHERS.md`: levantamiento de la mansión. No se modificó ningún bloque; la integración espera aprobación.

## Prólogo: la primera muerte (28-dic-2026): SIN COMPILAR NI PROBAR
- `campaign/Prologue`: tras despertar, al alejarse 45–90 bloques (o a los 2 minutos, si sigue cerca), tres Wolgarm rodean al jugador en una escena de 15 s (cámara por planos de `SceneCamPayload`, aullidos, latidos) y muere. Sin sangre ni detalles.
- Antes de la escena el punto de regreso se fija en el despertar (`ZeroCheckpoint.anchor`) y se bloquean los checkpoints hasta la muerte. Al volver, cuatro pensamientos; no se explica nada más.
- Una vez por jugador (`mzcheckpoint/prologo.properties`). No ocurre en creativo, espectador, pacífico, extremo ni si ya llegó a Valdoria. `/zeroprologo repetir` (operador) permite volver a verlo.
- Pendiente: música propia y la cinemática «Despertar» del comienzo.

## Habitantes de Valdoria (28-dic-2026): SIN COMPILAR NI PROBAR
- **15 habitantes** (nombres y voces propuestos): Benita, Rufo, Tadeo, Marga, Petra, Elvira, Bruno, Iker, Anselmo, Nilo, Ada (niñez), Hugo y Nadia (guardia), Ciro y Lena (viajeros, vienen cada 3 días). Misma entidad y sistema de diálogo que los cinco; datos en `npc/Residents.java`, voces en `ResidentScript`, modelos con `tools/npc/generar_habitantes.py`.
- **Conocimiento propio:** la crónica guarda quién presenció cada hecho y quién se lo contó. Cada vecino (también los cinco) habla solo de lo que sabe. Las noticias pasan al charlar (`TownLife`).
- **Alarma por cercanía:** la oyen quienes están a menos de 40 bloques; se refugian y después se juntan en la plaza. Los niños se quedan en casa si saben de una amenaza reciente.
- Ningún habitante muere ni desaparece por la historia todavía; el destino de cada uno en el Arco 3 está pendiente.

## Los cinco vecinos de Valdoria (28-dic-2026): SIN COMPILAR NI PROBAR
- `npc/` y `client/npc/`: Alden, Liria, Daren, Serah y Maelis, cada uno con guion (`TownScript` pone las reglas comunes), rutina con varios puestos, encargo y reacciones (arma, golpe, alarma, Return by Death). `npc.properties`, comandos `/zeronpc pick` y `donde`.
- Modelos, texturas y animaciones en formato Bedrock (`assets/mzcheckpoint/npc/`), generados por `tools/npc/generar_npcs.py`; `tools/npc/vista.py` los dibuja fuera del juego. No pasaron por Blockbench. Estilo como el de Echidna: proporciones de skin de Minecraft, pixel art plano y ropa en capas.
- `FloatingSweep` reescrito y registrado: solo hojas vanilla no persistentes y totalmente aisladas, en chunks recién generados, en columnas donde el generador pudo recortar árboles o hasta 64 bloques fuera de las construcciones. El Santuario completo, Priestella, Valdoria y la cueva quedan fuera. Reemplaza el barrido anterior descrito más abajo.
- `ArcService`/`ArcFiles`: algunos métodos ahora son públicos para los NPCs.
- **Pueblo vivo (crónica, `VillageLog`; ver arriba quién sabe qué):** se anota solo lo que de verdad pasa (llegada del jugador, encargos cumplidos, amenazas vistas, flores nuevas en el jardín, pedidos entregados) y cada vecino lo cuenta a su manera en el tema de novedades. Alden saluda a quien entra en la posada, Daren fabrica pedidos (lista al día siguiente), Serah da la alarma, Liria detecta flores nuevas y Maelis lo registra. En un jugador, Return by Death borra lo anotado después del punto de control. La campaña puede sumar hechos con `NpcService.record`, indicando quién los presenció. Sin compilar ni probar.

## Petelgeuse: pulido, barra propia y revisión estática (29-dic-2026): SIN COMPILAR NI PROBAR
- Barra de jefe propia (no se tocó la de la Ballena), reacciones fuera de los ataques, gestos coordinados de las manos y animaciones nuevas.
- Revisión: patas y brazos delanteros con cinemática inversa, y arreglos en manos, diálogos, arena y barra. Detalle en `PETELGEUSE.md`.

## Jefe Petelgeuse en la cueva (28-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo paquete `petelgeuse/`: cuatro fases, forma humana y arácnida, siete Manos Invisibles propias, tres cinemáticas y sonidos originales. Detalle en `PETELGEUSE.md`.
- Dependencia obligatoria nueva: GeckoLib 5.4.4 (`build.gradle`, `gradle.properties`, `fabric.mod.json`).
- Forma arácnida agrandada, con las patas hechas de Manos Invisibles.
- Agregados a `lang/` y `sounds.json`; comentario en `CaveService` y línea en `CUEVA_PETELGEUSE.md`.

## Control de calidad estático (sin compilar ni probar)
- Nuevo `tools/analisis_estatico.py` y `QA.md` (cómo revisar y riesgos pendientes).
- Corregido: la ficha `history/echidna_notes_3` tenía una pestaña de 8 caracteres y habría hecho fallar `EncyclopediaSim`.
- Corregido: tras Return by Death, una caída de la Ballena deshecha no podía volver a anotarse en Od Lagna durante 10 minutos.
- Corregido: `PriestellaBuildSim` daba 40 casas sin acceso porque su recorrido empezaba justo sobre una farola; ahora la rodea. La ciudad no se cambió.
- Corregido: `tools/verificar_proyecto.py` marcaba como no declaradas las músicas de la Ballena (nombres con dígitos y puntos).

## Arco 1: inicio de campaña y llegada a Valdoria (27-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo paquete `campaign/`: procedencia del mundo (`origen.properties`), una campaña por mundo, despertar y llegada a Valdoria por jugador (`arco1.properties`).
- Comandos `/zeroarco start`, `recuperar`, `migrar [confirmar]` e `info`.
- `RbdProbe` lee Return by Death por reflexión (provisional). Sin cambios en `valdoria/` ni en Return by Death. Modificados `RezeroCommand` (`allowed` público) y `fabric.mod.json`.
- Detalle en `docs/arco1/INICIO_CAMPANA.md`.
- `FloatingSweep` desactivado (sin registro en `fabric.mod.json`): podía borrar construcciones. La clase se conserva.

## Restos flotando alrededor de las construcciones (27-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo `worldgen/FloatingSweep`: en chunks recién generados junto a regiones, Priestella, cueva o Valdoria quita copas y troncos cortados (también de mods de biomas) y pedazos sueltos de hasta 8.000 bloques.
- No toca cofres, bloques del mod ni hojas persistentes. Los chunks ya generados no cambian.

## Port de hahueuh, bloque 10: lo que había quedado simplificado (27-dic-2026) — SIN COMPILAR
- Sonidos en magia, Pereza y Codicia: los de hahueuh, salvo los de origen ajeno, reemplazados por sintetizados propios (`tools/generar_sonidos_port.py`).
- Seis atributos entrenables (`/zerostats`); las protecciones prestan niveles; Entrenamiento e Instrucción doblan el progreso.
- Mobs con poder (aldeanos, brujas, illagers y Culto): magia (5 %), protecciones (15 %), manos invisibles (campeón y algunos líderes) y Corazón de León (1 %).
- Finger Grant (Manos invisibles presta golpe y agarre).
- Sigue sin portar: Fénix y Domain (chocan con Return by Death), envejecimiento, miasma y maná del ambiente, pantallas de gestión y del libro, alcance con la rueda, espíritus de mobs, y los modelos y animaciones de hechizos.
## Valdoria y el Gran Bosque (27-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo paquete `valdoria/`, comando `/rezero valdoria` y punto de aparición en los árboles gigantes para mundos nuevos. Detalle en `VALDORIA.md`.
- Modificados `NaturalWorldgen` (aldeas fuera de Valdoria), `RezeroCommand` y `fabric.mod.json`.

## Cueva de Petelgeuse pegada a Mathers (27-dic-2026): SIN COMPILAR NI PROBAR
- La búsqueda va en anillos desde Mathers y toma el primer sitio válido (antes: al azar entre 200 y 600 bloques). Separación mínima: 96 bloques.
- Solo afecta a cuevas que todavía no se eligieron.

## Cueva de Petelgeuse también en el mundo normal (27-dic-2026): SIN COMPILAR NI PROBAR
- Antes solo se generaba en mundos de regiones. Ahora también en cualquier mundo normal, a partir de 200 bloques del centro, y solo en chunks nunca generados.
- El prototipo del templo sigue sin cueva. Las cuevas ya guardadas no se mueven.

## Cueva de Petelgeuse: ampliación arquitectónica (26-dic-2026): SIN COMPILAR NI PROBAR
- Nuevo `cave/CaveExpansion`: prisión, santuario, biblioteca, lago, galería de puentes, cámara secreta, cuartos de apoyo y túneles.
- Modificados `CaveModel`, `CaveFeature`, `CaveSite`, `CaveService`. `/rezero cueva` lista los sectores nuevos.
- Solo para cuevas nuevas (`version=2`); las guardadas quedan igual. La arena y los cultistas no cambian.
- Respaldo: `backup/pre-ampliacion-cueva-1e78e1c`. Detalle en `CUEVA_PETELGEUSE.md`.

## Arco 1, Etapa 2, bloque 1 (26-dic-2026): SIN COMPILAR NI PROBAR
- Motor de diálogos común (`dialogue/`): la ceremonia del té usa `ScriptRunner`; `Conversation` para los vecinos (todavía sin NPC); el menú lleva su comando de respuesta.
- Return by Death con 2 o más jugadores: no revierte el mundo ni el inventario (`docs/arco1/RETURN_BY_DEATH_MODOS.md`). Mixin nuevo `SharedDeathDropsMixin`.
- `CheckpointLock` para bloquear checkpoints en el ataque y el jefe (todavía sin uso).

## Arco 1: documentos de diseño, Etapa 1 (26-dic-2026)
- Solo documentación: `AUDITORIA_ARCO_1.md` y `docs/arco1/`. No se modificó código ni recursos; nada compilado ni probado.

## Port de hahueuh, bloque 9: espíritus (27-dic-2026) — SIN COMPILAR
Adaptado de hahueuh 2.6.3 (NoiiLive), con permiso del autor. La geometría y texturas de Puck y Beatrice son de hahueuh; el resto del código es propio.
- Comunión (54/25/10/1 %), hasta 6 contratos, invocar, contrato temporal y artes; seis atributos; los espíritus suben de rango a los 15, 40 y 80 golpes.
- Se despiertan con Atraer espíritus o `/zeroespiritu despertar`. Puck y Beatrice: uno por mundo, solo con `/zeroespiritu contrato <nombre>`; Beatrice enseña Cruce de puertas, E.M.M. y E.M.T.
- Simplificado: los espíritus menores son solo partículas; sin nombres propios, niveles finos, gestión por pantallas, anclas, conversación ni espíritus de mobs.

## Port de hahueuh, bloque 8: protecciones divinas (27-dic-2026) — SIN COMPILAR
Las 54 protecciones de hahueuh 2.6.3 (NoiiLive) sin Fénix, adaptadas con código propio.
- Créditos del port: hahueuh es de NoiiLive; Re:Zero es de Tappei Nagatsuki.
- Sorteo al entrar por primera vez (25 %), rarezas 15/5/3/1, únicas por mundo. `/zerobendicion otorgar|quitar|azar`.
- El Santo de la Espada entrega a Reid; Hechicería enseña los 16 hechizos; afinidad Yin abarata la magia.
- Simplificadas: el mod no tiene los atributos entrenables del original, así que esos bonos son daño y dureza vanilla; Entrenamiento e Instrucción dan experiencia; Niebla quita ceguera y oscuridad; Razonamiento de la sal muestra el valor de la comida; Interrogar lee las protecciones; Arena solo ayuda en nieve polvo. Sin protecciones para mobs. Las afinidades de fuego, agua, tierra, viento y yang y Atraer espíritus dependen de los espíritus.

## Port de hahueuh, bloque 7: magia (27-dic-2026) — SIN COMPILAR
Comportamiento adaptado de hahueuh 2.6.3 (NoiiLive), con permiso del autor; el código es propio.
- Maná (se regenera; más rápido agachado y quieto), Od (agachado, cubre el maná que falta), desgaste de la puerta, tiempo de conjuro e interrupción por daño.
- 16 hechizos Yin. 1 de cada 4 jugadores nace con Shamak, Minya y Murak; los demás niveles se aprenden a los 15, 40 y 80 conjuros. `/zeromagia aprender <hechizo|todos>`, `/zeromagia sanar`.
- Cruce de puertas usa una dimensión nueva y vacía (`mzcheckpoint:pocket`) con una sala por jugador.
- Los agujeros negros y cráteres solo rompen bloques con `/zerosin destruccion true`, nunca en zonas protegidas.
- Simplificado respecto al original: efectos con partículas y efectos vanilla (sin entidades ni sonidos propios), Al Shamak retiene 15 s en vez de guardar a la criatura, sin magia de mobs, sin miasma ni maná del ambiente.

## Port de hahueuh, bloque 6: Codicia (26-dic-2026, rama `feature/hahueuh-completo`)
Comportamiento adaptado de hahueuh 2.6.3 (NoiiLive), con permiso del autor; el código es propio.
- Tres formas (30/65/5): Corazón de León (Corazón, Pequeño Rey, Fase material, Congelar objetos), Cor Leonis (marcar aliado, Cambio de base, Segundo cambio) y Echidna (Memorias del Mundo, Sobrecarga mental, Visiones). `/zerocodicia <forma>` o `/zerosin otorgar greed`. El libro no crea otra Echidna ni toca el Jardín.
- El campeón del Culto suelta el factor de Pereza si nadie lo tiene; si ya lo tiene alguien, el de Codicia (decisión propia).
- Return by Death restaura corazones implantados y aliados y apaga lo que esté activo.
- Simplificado: sin aumento de compatibilidad ni uso por mobs; Congelar objetos usa el objeto real en vuelo; las visiones se muestran con partículas (solo para quien lee); sin pantalla de vinculación del libro ni copias.
- Prueba `GreedRulesSim`. Sin probar en el juego.

## Port de hahueuh, bloque 5: Pereza (26-dic-2026)
- Manos invisibles en sus tres variantes (55/40/5), golpe y agarre rápidos, Factor de Bruja (un pecado por jugador) y Caja del Sabio. `/zerosin`.
- Sekhmet solo rompe plantas salvo `/zerosin destruccion true`; nunca toca zonas protegidas ni bloques con datos.
- Sin portar: cambio de alcance con la rueda, Finger Grant, uso de las manos por Petelgeuse o el Culto. Prueba `SlothRulesSim`. Sin probar en el juego.

## Port de hahueuh, bloque 4: armas y equipamiento (26-dic-2026)
- Espada del dragón Reid (requiere la protección del Santo de la Espada), kukri, hojas blanca y negra, garrote con pinchos, chándal, glintstone y sus menas (solo chunks nuevos), sal y doble empuñadura.
- Sin probar en el juego.

## Port de hahueuh, bloque 3: Morningstar (26-dic-2026)
Comportamiento adaptado de hahueuh 2.6.3 (NoiiLive), con permiso del autor; el código es propio.
- 20 de daño, velocidad 1.0, durabilidad 500, se repara con lingotes de hierro, admite los encantamientos de maza.
- Clic izquierdo: recoge y lanza la bola (cadena de 5 bloques; pega más cerca de la mano). Agachado: giro, de 10 a 35 según el impulso, y la cadena hace 3; un segundo clic encola otra vuelta. Un bloque corta el golpe. Los mobs que la llevan la lanzan.
- No rompe ni modifica bloques. Al morir se descarta el golpe en curso.
- Nuevo: `weapon/flail/`, `client/weapon/{FlailClient,Boxes}`, `tools/generar_morningstar.py`, prueba `FlailSim`.
- Sonidos, cadena y bola originales. Los dos íconos del objeto son de hahueuh.
- Sin probar en el juego.


## Port de hahueuh, bloque 2: Guiltywhip (26-dic-2026)
Comportamiento adaptado de hahueuh 2.6.3 (NoiiLive), con permiso del autor; el código es propio.
- Látigo: 10 de daño, velocidad 2.0, durabilidad 400, se repara con cuero. Clic izquierdo azota en barrido (agachado: en línea recta), 30 % de daño junto a la mano y 100 % en la punta. Clic derecho engancha: atrae entidades u objetos, o te impulsa hacia un bloque (sin daño de caída). Los mobs que lo llevan también lo usan.
- El gancho no arrastra a Echidna, la Ballena Blanca ni la figura de sombra (etiqueta `whip_immune`). No rompe ni modifica bloques.
- Nuevo: `weapon/whip/`, `client/weapon/WhipClient`, `tools/generar_latigo.py`, prueba `WhipRopeSim`.
- Sonidos y textura de la cuerda originales. Los dos íconos del objeto son de hahueuh.
- Al morir se descarta el gancho en curso (mismo enganche del bloque 1).
- Sin probar en el juego.

## Port de hahueuh, bloque 1: persistencia y base de habilidades (26-dic-2026)
Rama `feature/hahueuh` desde `feature/worldgen-regiones` (c8ac60a); respaldo en `backup/pre-hahueuh-c8ac60a`. Este bloque no contiene código ni recursos de hahueuh.
- Nuevo: `PlayerStateRegistry`, `power/{PowerState,AbilityBook,PowerPackets,PowerService}`, `client/power/PowerClient` (teclas R/G/V, barras y ranuras), comando de administrador `/zeropower`, prueba `PowerSim`.
- Enganche en Return by Death: `Rewind.PLAYER_STATE` con `capturePlayer`/`restorePlayer`; dos líneas nuevas en `ZeroCheckpoint`. La restauración existente no cambia.
- Al morir vuelven maná, Od y enfriamientos; las habilidades obtenidas, las ranuras y los máximos no retroceden.
- Todavía no hay habilidades registradas: las teclas no hacen nada.
- Sin probar en el juego.

## Rediseño de las cinemáticas del Jardín (12-dic-2026)
Entrada "El pecho se hunde" y salida "El precio saldado", desde cero (propuestas aprobadas por el usuario). Detalle en CINEMATICA.md.
- Nuevo: `cinematic/{GardenEntryTimeline,GardenExitTimeline,ViewMath}`, `client/cinematic/GardenFx`, sonidos `cine.breath/chord/tone`.
- Reescritos: `GardenIntroClient`, `GardenExitClient`. Ajustes: `GardenIntro` (asiento del jugador en la entrada, gestos de Echidna en la salida,
  tiempos), `SceneOverlay` (discos de luz), `EchidnaEntity`/`EchidnaModel` (gestos `G_REACH`, `G_CURTSY`), `TeaCeremony` (`echidna()`, `busyWithOther()`).
- Eliminados: `GardenIntroTimeline` y `GardenIntroSim` (reemplazados por los nuevos).
- No se tocan: `leviathan/`, Santuario, generación del Jardín, permisos, puertas ni posiciones. Backup: rama `backup/pre-jardin-cinematicas`.
- Probado: lógica pura (51 comprobaciones). Sin probar en el juego.

## Salir del Jardin hablando con Echidna y subtitulos (17-dic-2026)
- Menu de Echidna: nueva opcion "Despertar y volver al Santuario" (nodo `wake`, `end_wake` en `CeremonyScript`): ella se despide (reutiliza su clip `closing_02`; la primera frase es solo texto, sin voz) y arranca la cinematica de salida con el jugador todavia sentado, sin tener que usar el clic derecho agachado en la silla (ese camino y `/zerogarden leave` siguen igual). "Irme ya" no cambia.
- Subtitulos (`SubtitlePayload`, `client/SubtitleClient`): abajo al centro, fuente de Minecraft, caja negra semitransparente por linea, nombre del que habla (Echidna en lila, el jugador en celeste), fundido de entrada y salida; duracion = lo que dura la linea o su clip de voz. Lo que "dice" el jugador al elegir una opcion tambien se subtitula y ella espera a que termine para responder. El chat sigue igual. Se ocultan durante las cinematicas (HUD oculto). Sin verificar en el juego.

## Cinematicas del Jardin mas largas y con varios planos (17-dic-2026)
- Entrada ~15 s -> ~49 s: cuatro planos con corte al latido (confusion, miedo, vertigo, caida), destello frio en cada corte, barras de cine, zumbido y respiracion que se acelera, latidos que aceleran hasta un golpe a los 25,2 s, luz que se junta hacia el pecho y apertura sentado de 8 s con acercamiento lento a Echidna. Salida ~13 s -> ~34 s: tres planos (asiento, vista lateral amplia con el cuerpo del jugador, asiento cercano), despertar de 7 s. Sin texto en pantalla (elegido por el usuario).
- Archivos: `GardenEntryTimeline`, `GardenExitTimeline` (puras, tests `GardenEntrySim` 80 y `GardenExitSim` 23), `GardenIntroClient`, `GardenExitClient`; en `GardenIntro` solo los tiempos limite (FADE_FALLBACK 45 s, AWAKEN_MAX 24 s, CLOSING_MAX 40 s, WAKING_OUT_MAX 14 s). Sin verificar en el juego; el plano lateral de la salida (posicion de camara al norte de la mesa) es una suposicion de la geometria.

## Ajuste del show de props (17-dic-2026)
- Entrada: se quita el deslizamiento de la silla de Subaru (desde su vista nunca se ve). Se mantiene el vaiven de la sombrilla y, en la salida, la silla de Echidna que se retira al levantarse. El colgante en la mano se confirmo en el juego.

## Correcciones tras la prueba en el juego (17-dic-2026)
- `GardenProps`: las sillas (y la sombrilla) aparecian corridas medio bloque porque `/summon` con coordenadas enteras centra en x/z; ahora se invoca con decimales (`.0`) y el `block_display` queda exacto sobre el bloque.
- Entrada: el colgante de cristal se ve en la mano del jugador durante la escena (solo cliente: se cambia la mano en el cliente y se devuelve el item real antes del blanco y en cualquier salida). Sin verificar en el juego.

## Props animados en las cinematicas del Jardin (17-dic-2026)
- Nuevo `garden/GardenProps` + `cinematic/PropMath` (pura, `PropSim` 1212 comprobaciones): mientras una cinematica lo pide, la sombrilla (encaje y remate) y las dos sillas se sustituyen por `block_display` del mismo bloque y estado (misma imagen) y se animan con interpolacion; al terminar vuelven los bloques reales. Sombrilla: vaiven de brisa (~2,6 grados, giro rigido sobre la punta del mastil). Entrada: la silla de Subaru aparece retirada y se desliza bajo el al abrirse el iris. Salida: la silla de Echidna se retira cuando ella se levanta para la reverencia.
- Tocados: `GardenIntro` (init, acquire en `seat`/`beginExit`, release en `dropSeat`/`finishExit`, dos senales de silla). NO tocados: `GardenPlan`, `GardenService`, generacion, portal, puertas, Santuario, `leviathan/`.
- Seguridad: refcount por jugador (varias sesiones comparten el show), perro guardian de 40 s, cierre del servidor restaura, y una marca `mzcheckpoint_garden_props.flag` en el mundo hace que, si el servidor muriera en medio, el siguiente arranque reponga los bloques y borre los displays. Solo se activa si el Jardin esta construido.
- Sin verificar en el juego: el origen de un `block_display` (se asume la esquina del bloque).

## Retexturizado del set del Jardin (16-dic-2026)
- Sombrilla (encaje lavanda sin costuras, rosetas y malla), taza (porcelana con filete dorado, florecitas, platillo, asa y te), sillas (hierro con sombreado, travesanos, brazos y respaldo de filigrana calado) y mesa (tapa decorada). Remate de la sombrilla en dorado.
- `tools/art/gen_garden_resources.py` (idempotente): texturas nuevas `garden_filigree`, `garden_tabletop`, `garden_gold`, `garden_tea`; `garden_iron`, `garden_cup` y `garden_lace` rehechas con su propio generador (el resto de texturas no cambia). Modelos de mesa, silla, juego de te y remate rehechos; mismas posiciones y cajas de colision.
- Ambiente en las cinematicas (`GardenFx.tableAmbience`, `chairSettle`; solo cliente): vapor en las tazas, petalos que caen de la sombrilla y polvo al apoyar la silla al abrir la entrada; en la salida el vapor se apaga tras bajar la taza. Sin tocar el servidor.
- `GardenClient`: la silla se registra en la capa cutout (el respaldo tiene transparencia). Sin verificar en el juego.

## M1: rediseño visual de la sombra (11-dic-2026)
- La imagen fija se sustituye por tres capas procedurales (borde, frente y bruma), todas en negro puro y con el centro despejado.
- Las formas se transforman despacio: secuencias de 17 y 23 fotogramas en bucle sin salto.
- La sombra avanza cuando crece el olor y se repliega cuando baja, en combate o en cinemáticas, con una deriva lenta no periódica.
- No usa shaders. Mantiene el tope del 16 %, `/zerosombra` y el cálculo del olor sin cambios.
- Detalle en la sección 4 de `OLOR_DE_LA_BRUJA.md`. Pruebas puras: ScentSim 46/46. Sin validar en Minecraft.

## M1: aclaraciones (11-dic-2026)
- La vida media del olor fresco ya se puede configurar por mundo, en `<mundo>/mzcheckpoint/witch.properties` (`freshHalfLifeMinutes`). Por defecto son 12 minutos, y es una adaptación, no algo del canon.
- La sombra de los bordes de la pantalla es ahora una presencia muy sutil:
  - opacidad máxima del 16 %;
  - el centro queda despejado;
  - imagen fija;
  - se dibuja debajo del HUD;
  - se retira en combate, en cinemáticas y cuando la visión es difícil;
  - es regulable o desactivable con `/zerosombra` o con `config/mzcheckpoint-client.properties`, solo en lo visual.
- `OLOR_DE_LA_BRUJA.md`: se añade la revisión de la sombra (sección 4) y una propuesta del tabú con su tabla de referencias (sección 6). El tabú no está implementado.
- Las pruebas puras pasan (ScentSim 37/37). No está compilado con Gradle ni probado en Minecraft.

## M1: Olor de la Bruja en dos capas (11-dic-2026)
- El olor (miasma de la Bruja de la Envidia) pasa a tener dos capas: sedimento, que sube +20 por muerte con tope de 600 y nunca baja (canon), y olor fresco, que sube +150 por muerte y se disipa con una vida media de 12 min (adaptación).
- El total y los niveles mantienen su significado para el resto de sistemas.
- Guardado compatible: se añade el registro `w2` y se migra el valor antiguo sin perder nada.
- Nada de la Bruja ocurre en el Jardín de Echidna.
- Se retira la reacción de los monstruos y animales vanilla al olor.
- Sombra en los bordes de la vista según el olor de cada jugador (`client/witch/WitchClient`).
- Detalle y fuentes en `OLOR_DE_LA_BRUJA.md`; progreso en `SYSTEMS_REWORK_PROGRESS.md`.
- Pruebas puras en verde (ScentSim 19/19). Sin compilar con Gradle ni probar en Minecraft.

## Parpadeo en la muerte común; manos y miasma en los recuerdos (11-dic-2026)
- Muerte común: se quitan la sangre y los efectos; queda solo un parpadeo.
- Completa y bucle: las manos y el miasma siguen visibles durante los recuerdos y el negro.
- Sin compilar ni probar.

## Latidos (11-dic-2026)
Sonido con armónicos (antes casi inaudible) y siguen durante los recuerdos y el negro. Sin compilar ni probar.

## Cinemáticas: salpicadura, despertar y recuerdos (11-dic-2026)
- La sangre ya no aparece toda junta: barre la pantalla desde el lado del estallido, cada gota vuela, impacta y se expande.
- Muerte común: al reaparecer se abren los ojos (sin bloquear el control), en vez del fundido desde negro.
- Recuerdos (versiones completa y bucle): estilo de montaje con desenfoque radial, tinte verde y luego rosa/violeta,
  viñeta fuerte y fundidos entre capturas de la propia partida. No incluye fotogramas del anime.
- Sin compilar ni probar (a pedido).

## Muerte común: salpicadura de estallido (11-dic-2026)
La sangre ya no crece sobre la pantalla: llegan 110 gotas de golpe desde fuera de cuadro, estiradas en la dirección
del impacto. Sin probar en el juego.

## Return by Death: correcciones tras la prueba en el juego (11-dic-2026)
- Vuelven los audios originales (`death_sfx`, `death_chime`, `loop_break`) en sus momentos de antes.
- Manos y miasma rehechos como animación (cuadros en bucle + movimiento en tiempo real).
- Muerte común: sangre, negro y control inmediato al reaparecer (sin gris, sin parpadeo, sin cámara forzada).
- Retirados los sonidos sintetizados que los reemplazaban (`hand`, `loop`, `memory`, `comeback`).

# Integración con el terreno (2026-12-10)

Causas encontradas: no se quitaba nada por encima de las plantillas (árboles y montañas las atravesaban); cada construcción tomaba la altura media del suelo, que desplazaba su agua; el relleno bajo el terreno se limitaba a 14 bloques (montañas huecas) y las bases altas no tenían ladera (cortes rectos); los árboles de chunks vecinos caían sobre lo ya colocado.

- Alturas: se usa la Y original del mapa (su agua está en Y=62, como el mar vanilla). `great_tree` sigue el suelo. Las reglas de elección de sitio no cambian.
- Sobre cada columna construida se quitan solo bloques naturales. Debajo se rellena el hueco (sin límite en mathers y templo; 14 en el Gran Árbol; 32 en el resto).
- Alrededor: rampa de 48 bloques que corta o rellena hasta el terreno natural. No rellena agua natural junto a agua de la región; en hondonadas secas hace un borde en vez de inundar.
- Los árboles de chunks vecinos se retiran de encima de las construcciones.
- `/rezero tp pleiades`: lleva a la Atalaya (`augria_tower_ice`). Las salas pradera y túnel siguen reservadas.
- Datos nuevos: `regions/terrain/*.col.gz` (de `gen_terrain.py`).
- Los chunks ya generados no cambian: hace falta un mundo nuevo (o zonas sin explorar; las alturas guardadas de un mundo anterior se conservan).
- Límites conocidos: bloques de estructuras vanilla (aldeas, etc.) no se borran; un árbol de un chunk vecino puede meter hojas en un patio abierto por debajo del techo.
- Prueba corta (`smoke_integracion.py`, CI, commit 930d422, semilla 8675309): mathers 100 % y port_bloodsand 96,9 % de una pieza, 0 bloques naturales encima. No cubre las demás regiones, laderas ni agua.
- Aspecto, agua y laderas: **sin verificar en el juego**.

## Cinemáticas rehechas: Return by Death, entrada y salida del Jardín (10-dic-2026)
Ver `CINEMATICA.md` y `ANIMATIONS_PROGRESS.md`. Copia anterior: rama `backup/pre-cinematicas`.
- Return by Death propio (no depende de Respawn Recap), en 3 niveles, con protección de daño mientras no hay control.
- Entrada al Jardín con silencio, caída, despertar y plano de revelación. Salida nueva. 12 sonidos y 2 texturas originales.
- Compartidos tocados: `ZeroCheckpoint.java` (aviso al morir y al restaurar), `GardenService`, `GardenIntro`,
  `GardenGateService` (no reactivar hasta salir), mixins de cámara/render, `fabric.mod.json`, `sounds.json`.
- Retirados por reemplazo: `MemoryReel`, `MemorySelector`, `ReviveFilter`, `CameraRig`, `CinematicTiming`, `ReviveAudio`,
  `TimelineCheck`; entrypoints `ZeroCheckpointClient` y `ReplayGuard` (las clases siguen en el JAR, sin cargarse).
- Sin probar en el juego.

## Augria: comparación de sitios (medición, commit e885c66, semilla 8675309, reglas previas al cambio de altura)
Solo existen 5 sitios distintos (6333 candidatos revisados). Tramos válidos de 29: (5024,-2416) 5, actual; (3488,-7984) 9; (3632,-8384) 11, el mejor; (-3568,-1328) 9; (960,5120) 8. La selección de sitio no se modificó.

# Augria: caminos por tramos (2026-12-10)

- Verificado con `smoke_augria.py` (CI, semilla 8675309, commit f6d655c): torre y capital con sitio; 5 de 29 tramos colocados, 24 omitidos. El smoke completo no se volvió a ejecutar tras este cambio; persistencia de `augria.omitted` tras reiniciar sin probar.

- Causa: la caja completa de `augria_roads` (1550x1400) se validaba como una construcción más y dejaba a torre y capital sin sitio.
- El sitio lo deciden solo la torre y la capital (mismas reglas). Los caminos se dividen en tramos de 192x192 sobre la disposición original; cada tramo usa la misma regla de bioma y relieve y además se omite si el suelo queda a más de 20 bloques del nivel del camino (valor de diseño). Offsets X/Z originales; la altura mantiene la diferencia original con la capital.
- Los tramos omitidos quedan en `rezero_regions.properties` (`augria.omitted`), en el log y en `/rezero info augria`. Un camino con tramos omitidos queda cortado ahí.
- Toda la modelación de terreno de un grupo se hace antes de colocar sus plantillas, para que la ladera de un edificio no corte caminos.

# Regiones: corrección de entrada al mundo y Augria (2026-12-10)

- **"Datos del jugador no válidos":** causa confirmada en el `latest.log` del usuario: `NullPointerException` en `RezeroCommand.allowed` al enviar la lista de comandos al jugador que entra (fuente sin servidor). No era corrupción de datos. Corregido; `check_regions.py` ahora rechaza un permiso que use `getServer()` sin comprobar null. No se reprodujo ni se verificó con un cliente: probar en el juego.
- **Augria:** con las 5 construcciones en un solo bloque no había sitio (semilla de prueba: 0 de 4474 candidatos). Se separó en tres sitios, sin cambiar sus reglas de bioma: `augria` (caminos, torre, capital), `port_bloodsand` y `elven_lake_city` (en el mapa original son "independent_regions"). Ya no conservan su posición relativa original (decisión de diseño). Se busca primero sobre desierto (Augria) y playa (puerto). El puerto exige además océano a 48 o 96 bloques de su huella.
- Destinos nuevos: `/rezero tp port_bloodsand` y `/rezero tp elven_city`. 8 grupos (las 6 regiones originales; Augria en 3).
- Fabric: `fabricloader >=0.17.3` (lo exige Fabric API 0.141.1). El rechazo de mods solo ocurrió en el entorno de desarrollo; el juego del usuario (Loader 0.20.1) cargaba bien. La prueba automática de cliente se retiró: las clases precompiladas (intermediary, ver CLASES_PRECOMPILADAS.md) no arrancan en desarrollo.
- Usar un **mundo nuevo**: las ubicaciones se guardan por mundo y no se recalculan.

## Optimización de recursos (2026-12-06)
Ver `OPTIMIZACION_RECURSOS.md`: PNG recomprimidos sin pérdida (verificados píxel a píxel) y 57 OGG de Echidna recomprimidos (calidad 4); recursos del JAR 5,60 → 4,76 MB (−15,0 %). Mismos nombres y rutas, sin cambios de código. Sin compilar ni probar en Minecraft (`gradlew` no pudo ejecutarse); los OGG de Echidna no se escucharon.

## Auditoría de limpieza (2026-12-06): no se eliminó ningún archivo
Ver `AUDITORIA_LIMPIEZA.md` (nada con obsolescencia demostrada; los `demos/*.wav`, `previews/` y recursos de la Ballena quedan como dudosos o reservados) e `INSTALACION_DEL_MUNDO.md` (instalación real: `instalar_mundo.bat`, no hay `.ps1`). No hay JAR: `gradlew` no pudo ejecutarse.

## Mapa Re:Zero, Etapa 5 (2026-12-06): barrera del mapa y limpieza; SIN COMPILAR NI PROBAR EN MINECRAFT
- **Barrera (`BarrierService`, `MapZones`):** ya no está pausada. En mundos de mapa rodea la ruina de la tumba y la aldea: centro -306,-1159, radio 224, 64 pilares (esquina más lejana a 216; MapSim lo comprueba). Conserva cristales, comandos `/zerobarrier`, persistencia, efectos, Return by Death. Un pilar nunca se coloca sobre obras humanas (`MapGuard`). El spawn del mapa (-204,65,-642) queda fuera.
- **Migración 3 (`MapCleanup`):** quita la ballena de bloques identificada por medición (46.424 bloques no-aire en Y>=206, X 109..335, Z -1350..-1111; el árbol se respeta) con respaldo previo en `mzcheckpoint/backup_migracion3_ballena.txt`, 2 chunks cada 2 ticks, reanudable; y apaga los bloques de comandos con la regla de juego. Solo al terminar se guarda `migration=3`.
- **Ballena Gigante:** NO se modificó. `MapTreeFall.start(server)` queda listo; la Ballena no tiene una fase posterior a stage 6 (15 %) donde conectarlo sin inventar su guion: al decidir cuándo cae el árbol, llamar a esa función (o `/zeromap arbol caer`).
- `gradlew clean build` no se pudo ejecutar (sin red). MapSim 35/35.

## CORRECCIÓN URGENTE (2026-12-06): NullPointerException en `RezeroMap.admin` desconectaba al jugador al entrar
- **Causa:** `RezeroMap.admin` (línea 46) hacía `s.getServer().isSingleplayer()`. Brigadier evalúa `requires` también al enviar el árbol de comandos al jugador que entra, con una fuente cuyo servidor es `null` → NPE → desconexión.
- **Corrección:** `admin` ahora comprueba `getServer() != null` (mismo resultado en el resto de casos). `MapTreeFall` usa esa misma función. Mismo arreglo en los dos `admin` de `CultService` y `EcosystemService`, que también se usan en `requires`.
- `decide` y `prepare` (inicialización del mundo) capturan cualquier error y lo registran: un fallo ahí ya no puede sacar al jugador. `world_init.properties` y la inicialización única no cambian. Return by Death no se tocó. No se borra ni se recrea ningún mundo.
- **Build:** `gradlew clean build` NO se pudo ejecutar aquí (el wrapper no puede descargar Gradle: sin red). NO probado en Minecraft.

## Mapa Re:Zero, Etapa 4 (2026-12-06): Mabeasts y Culto activos en el mapa; SIN COMPILAR NI PROBAR EN MINECRAFT
- `EcosystemService` y `CultService` ya no están pausados en mundos de mapa. Zonas protegidas fijas (`map/MapZones`: Santuario y árbol medidos; mansión, capital, castillo, coliseo y Pléyades con radios estimados) más `map/MapGuard` (no construyen sobre bloques de obra humana).
- Nidos y cuevas de Mabeasts solo en bosque/bosque oscuro/taiga. Campamentos del Culto solo en bosque/taiga/bosque oscuro. Las patrullas del Culto aparecen sobre caminos (`dirt_path`, que son el 1,3 % de la superficie del mapa) y marchan siguiendo el camino.
- `RezeroMap`: la migración 2 y su guardado ya no pueden tumbar el servidor (se registran y se reintentan).
- No hay construcciones antiguas de Atalaya/árbol que limpiar en mundos de mapa: nunca se construyeron ahí.
- Pendiente real: barrera nueva y pueblo protegido, limpieza de la ballena de bloques y bloques de comandos del mapa, conectar la Ballena a `MapTreeFall.start`.

## Mapa Re:Zero, Etapa 3 (2026-12-05): Gran Árbol del mapa como árbol principal; SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `ARBOL_MAPA.md`. Nuevo: `map/MapTreeFall` (caída persistente, comando `/zeromap arbol caer|estado`, entrypoint). Modificado: `LifausService.load` (sitio fijo en mundos de mapa; no cancela una caída en curso), `fabric.mod.json`. Falta conectar la fase final de la Ballena a `MapTreeFall.start`.

## Mapa Re:Zero, Etapa 2B parcial (2026-12-05): sala del colgante y puerta de la tumba; SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `SANTUARIO_MAPA.md`.
- Nuevo: `map/MapSanctuary` (geometría pura), `map/SanctuaryBuilder` (migración 2 con respaldo), `map/TombDoor` (puerta por jugador, entrypoint en `fabric.mod.json`).
- Modificado: `RezeroMap` (migración 2), `MapRules` (MIGRATION=2), `StructureService.gardenGatePos`, `GardenService.leave` (una línea), `MapSim` (26 OK).
- Pendiente: Santuario antiguo, árbol, barrera, limpieza, Mabeasts, Culto. `gradlew clean build` no ejecutado (sin red).

## Mundo base Re:Zero, Etapa 2A (2026-12-05): plantilla de mundo; mod SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `MUNDO_BASE.md`.
- Nuevo: `tools/.../WorldInstaller` (pack/install), `instalar_mundo.bat|sh`, `empaquetar_mundo.bat|sh`, `MUNDO_BASE.md`.
- Modificado: `map/RezeroMap` (detecta `mzcheckpoint/template.json`, inicialización única con `world_init.properties`), `map/MapRules`, `MapSim`, `mzcheckpoint.mixins.json`, `MAPA_REZERO.md`.
- Eliminado: importador de chunks (`ChunkMapRezeroMixin`, `MapSource`, `MapPack`, `ExportarMapa`, `exportar_mapa.bat`); ya no hay 310 MB en el jar.
- Probado: MapSim 21 OK; paquete e instalación con el mapa real. NO hecho: Santuario, árbol, barrera, limpieza, Mabeasts, Culto (Etapas 2B+); `gradlew clean build` (sin red).

## Mapa Re:Zero, Etapa 1 (2026-12-05): exportador verificado; mod SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `MAPA_REZERO.md` y `AUDITORIA_MAPA_REZERO.md`.
- Nuevo: paquete `map/`, `mixin/ChunkMapRezeroMixin`, `tools/com/mzcheckpoint/map/`, `exportar_mapa.bat`, comando `/zeromap info|tp`.
- Modificado: `fabric.mod.json`, `mzcheckpoint.mixins.json`, `build.gradle` (sourcesJar), y una línea de pausa en mundos de mapa en `StructureService`, `BarrierService`, `ForestService`, `CultService`, `EcosystemService`, `LifausService`.
- Conservado: ningún sistema eliminado; mundos existentes sin cambios.
- Pendiente: Etapas 2 a 5. `gradlew clean build` no ejecutado (red bloqueada).

## Corrección de compilación: hitbox y bioma (2026-12-04)
- **Causa 1:** 1.21.11 NO tiene API multipart genérica (ni `PartEntity`, `isMultipartEntity` ni `getParts`; solo el Ender Dragon está tratado aparte). `LeviathanPart` pasa a ser una entidad normal invisible (`mzcheckpoint:leviathan_part`, sin guardado, sin colisión) que el servidor mueve y redimensiona cada tick sobre la pose real; la ballena crea las que falten y cada parte se borra sola si su dueña desaparece. Se conservan las 22 cajas (cabeza/cuerpo/cola/aletas), `LeviathanHitboxes` y `hurtPart`/`lastHitZone`. Selección = partes; colisión física = solo caja principal contra el terreno (nada colisiona con jugadores); zonas de impacto = `lastHitZone`. Clones: `setClone(true)` → reacción visual (evento 2) y daño real 0 (`LeviathanHitboxes.appliedDamage`); aún no existen clones (Etapa 5).
- **Causa 2:** `LevelChunkSection#setBiome` no existe con esa firma. Ahora se usa el mecanismo de `/fillbiome`: `ChunkAccess#fillBiomesFromNoise(BiomeResolver, Climate.Sampler)` con un resolver que conserva el bioma anterior fuera del cuadrado + `markUnsaved` + `resendBiomesForChunks`. El bioma sigue registrado por datapack.
- Archivos: nuevo `client/leviathan/LeviathanPartRenderer`; modificados `LeviathanPart`, `LeviathanEntity`, `LeviathanEntities`, `LeviathanClient`, `LeviathanHitboxes`, `LifausService`, `LeviathanHitboxSim`, documentos. Nada eliminado.
- Sin jars ni Gradle aquí: **no compilado**; solo pruebas puras (LeviathanHitboxSim 37, LeviathanSim 2695 OK) y revisión de sintaxis. APIs aún sin verificar: `Entity#hurtServer/isInvulnerableTo/refreshDimensions/getDimensions/shouldBeSaved`, `EntityType.Builder#noSave/noSummon`, `EntityDimensions.scalable`, `EntityRenderer(Context)/createRenderState`, `BlockPos.containing(double,double,double)`, `ChunkAccess#fillBiomesFromNoise/getNoiseBiome`, `ChunkMap#resendBiomesForChunks`.
- Limitación: las partes se sincronizan por red como entidades (movimiento cada tick), así que la caja puede ir 1–3 ticks por detrás del modelo.

## Bioma exclusivo + hitbox multi-parte (2026-12-04)
**Nuevos:** `lifaus/LifausTerrain` (geometría pura), `leviathan/LeviathanHitboxes` (cajas derivadas del modelo), `leviathan/LeviathanPart` (sub-caja), `data/mzcheckpoint/worldgen/biome/bruma_de_la_corona.json`, `tools/com/mzcheckpoint/lifaus/LifausTerrainSim.java`, `tools/com/mzcheckpoint/leviathan/LeviathanHitboxSim.java`.
**Modificados:** `lifaus/LifausSite` (RULES=3: sin Plains, relieve tolerado 30/paso 10, baseY = mediana), `lifaus/LifausData` (progreso `e`/`b` de terreno y bioma; `levels()`), `lifaus/LifausService` (nivelado, asignación del bioma, niebla ambiental, pre-vuelo de radio 190, orden terreno→árbol→pradera→arena, info), `leviathan/LeviathanEntity` (multi-parte, `hurtPart`, `lastHitZone`, no seleccionable), `leviathan/LeviathanEntities` (solo comentario), `lang/es_es.json` y `en_us.json` (nombre del bioma), `tools/.../LifausPlainsSim` (ajustada a reglas v3), documentos. **Eliminados:** nada.

## Ballena Gigante — Modelo del Leviathan reemplazado por el Hakugei del propio usuario (2026-12-04)
**Origen:** `hakugeinew.geo.json` + texturas `hakugeinew{healthy,damaged,bloody,dying}.png` del mod rezeroexperience (del usuario). **Nuevo:** `tools/art/import_hakugei.py` (convierte Bedrock/Geckolib -> `LeviathanLayout`, 162 partes / 272 cubos; cubos con rotación propia pasan a partes hijas), texturas `leviathan.png` (healthy, 2048x2048) y `leviathan_{damaged,bloody,dying}.png` (aún sin usar; para las heridas progresivas de la Etapa 4), `previews/leviathan_hakugei/`. **Modificados:** `LeviathanLayout` (regenerado; `Part` ahora lleva rotación de reposo; escala 1.6 ⇒ ~60,6 bloques de largo, cuerpo 8, envergadura 45, alto 17), `LeviathanModel` (rotación de reposo + animación sobre los huesos del Hakugei; nombres estables torso/head/jaw/horn/tail_1..3 conservados), `LeviathanRenderer` (centro de giro según el modelo), `LeviathanSim` (comprobaciones del modelo nuevo). **No tocados:** entidad, registro, vuelo, hitbox. `gen_leviathan.py`/`preview_leviathan.py` quedan obsoletos (NO ejecutar gen_leviathan: sobrescribiría el layout). Sin Gradle ni prueba en juego.

## Ballena Gigante — Etapa 2, correcciones finales: niebla real + Plains 400x400 (2026-12-04)
**Niebla:** causa probable de "solo partículas": `LifausFogMarkerMixin` apuntaba a `FogRenderer` por String (`targets=`), que Loom NO remapea a nombres de producción, así que el gancho nunca se aplicaba. Ahora es `@Mixin(FogRenderer.class)` (clase literal, remapeada al compilar). El gancho (descriptor `(ByteBuffer,int,Vector4f,float x6)V`, confirmado contra la documentación Yarn de `FogRenderer.applyFog` 1.21.7) acorta las 6 distancias de niebla (terreno, distancia de render, cielo, nubes) y tiñe el color a gris-blanco. Se eliminaron las partículas. La niebla es solo para participantes del encuentro (nada de niebla ambiental para el resto), con refresco cada 100 ticks y expiración en cliente a los 20 s, desconexión, fin, salir del área/dimensión, parada del servidor o error. Comandos: `/zerotree encounter start <jugadores> | stop [jugadores] | list | density <0-100>` (reemplazan a `/zerotree fog`).
**Ubicación:** `LifausSite` v2 (reglas `RULES=2`): bioma Plains real (centro 100% Plains, ≥90% Plains/Sunflower en 400x400), agua ≤2%, nada bajo el mar, relieve ≤14 en el área, pendiente ≤6 entre muestras de 25 bloques, centro ±24 con ≤5 de desnivel, sin zonas importantes (Santuario, cristales, Culto) en toda el área, sin aldeas a 300 (consulta `findNearestMapStructure`, solo para candidatos finalistas). Candidatos descartados, nunca "el menos malo": si ninguno sirve no se construye. Búsqueda progresiva (≤8 ms cada 2 ticks) con progreso guardado (`r` = candidato siguiente); sitio a 600..6000 del origen. Datos: nueva línea `g` (versión de reglas). Un sitio guardado con reglas viejas y SIN construcción se elige de nuevo; si ya hay construcción o FALLEN se conserva donde está.
**Nuevos:** `tools/com/mzcheckpoint/lifaus/LifausPlainsSim.java`. **Modificados:** `LifausSite`, `LifausData`, `LifausService`, `LifausFog`, `LifausFogHook`, `LifausFogPatch`, `LifausFogMarkerMixin`, `LifausClient`, `LifausSim`/`LifausFixSim` (bloques de elección de sitio movidos a LifausPlainsSim), stub `tools/org/joml/Vector4f.java`, documentos. **Eliminados:** partículas del cliente; comandos `/zerotree fog`. Sin Gradle ni prueba en juego.

## Ballena Gigante — Etapa 2, segunda pasada (2026-12-03)
**Nuevos:** `lifaus/LifausArena`, `client/lifaus/{LifausFogState,LifausFogHook}`, `mixin/lifaus/{LifausFogPlugin,LifausFogPatch,LifausFogMarkerMixin}`, `mzcheckpoint.lifaus.mixins.json` (required:false), `tools/com/mzcheckpoint/lifaus/LifausFixSim.java`, `tools/org/joml/Vector4f.java` (stub de prueba). **Modificados (solo ampliados):** `LifausData` (arena, preflight, skip), `LifausSite` (zonas a evitar), `LifausFog` (apply), `LifausService` (evitar zonas, revision previa, arena, orden del flag), `LifausClient`, `fabric.mod.json` (segunda config de mixin, opcional), documentos. **Eliminados:** nada. Sin Gradle ni prueba en juego.

## Ballena Gigante — Etapa 2: Llanuras de Lifaus y Árbol de la Bruma / Gran Árbol de Flugel (2026-12-03)
**Nuevos:** paquete `lifaus/` (GreatTreeModel, LifausData, LifausSite, LifausMeadow, LifausFog, LifausFogPayload, LifausBlocks, LifausService), `client/lifaus/LifausClient`, `tools/com/mzcheckpoint/lifaus/LifausSim.java`, `tools/art/gen_flugel_resources.py`, `tools/art/preview_lifaus.py`, texturas/modelos/blockstates/items `flugel_*`, `previews/lifaus_stage02/`, `WHITE_WHALE_PROGRESS.md`.
**Modificados:** `fabric.mod.json` (3 entrypoints), `lang/en_us.json` y `es_es.json` (4 claves), `LEVIATAN_PROGRESS.md`, `ESTADO_DEL_PROYECTO.md`, `CAMBIOS.md`. **Eliminados:** nada. Sin compilar con Gradle ni probado en juego; niebla de renderizado real pendiente (ver LEVIATAN_PROGRESS.md).

## Echidna duplicada en la 2ª visita al Jardín (2026-12-03)
**Hipótesis (sin confirmar en juego):** `TeaCeremony.ensureEchidna` solo ve entidades YA cargadas; en la 2ª entrada la Echidna guardada puede cargarse después de que se creó una nueva, quedando dos en la misma silla (parece una cabeza bajo otra). **Cambio:** `dedupeEchidna` (cada 20 ticks con jugadores en el Jardín) descarta todas menos la de la sesión activa (o la primera). Si el síntoma persiste, la causa es otra (ver tarea de diagnóstico en ESTADO).

## Corrección tras primer build en Windows (2026-12-03)
`CrystalService`: `AbstractVillager` en 1.21.11 está en `net.minecraft.world.entity.npc.villager` (import corregido). Era el único error de `compileJava` (2 ocurrencias del mismo símbolo).

## Integración maestra (2026-12-03)
Fusión de pack_hunt + audio_mabeasts_v2 + ecosystem + crystal_protection_system sobre v7. Conflictos resueltos a mano en `Wolgarm`, `MabeastGoals`, `Wagpig`, `BlackWingedRat`, `fabric.mod.json`, `pickaxe.json` y documentos (ver INTEGRACION.md). Añadido: zona `EcoProtection` de cristales en `EcosystemService`. `Wolgarm.tick()` unificado (manada + respuesta al aullido); `MabeastGoals.packLeader` unifica el líder guardado (v9) con el respaldo por UUID (audio).

# Cuenta 5 - Ecosistema de las Mabeasts (2026-12-02)

## Cuenta 5 (parte 4) - Radio del ecosistema ampliado a 32 bloques
- `EcoModel.MAX_EXTENT` 24 -> **32**. Centro del sitio ahora a 32..95 bloques dentro de su región de 128: separación mínima entre sitios 65 > 64, así que las huellas de dos sitios nunca se solapan ni salen de su región.
- Guarida: rastros de 9-12 pisadas (≈18-26 en total, llegan a ~30 bloques) y árbol marcado al final de cada uno; más vegetación aplastada y arbustos; un árbol marcado extra hasta 26 bloques.
- Nido: plumas sueltas hasta ~28 bloques del nido y 3 troncos arañados cerca.
- Territorio Wagpig: rocas, surcos, plantas aplastadas y 3 revolcaderos (de 2 bloques) repartidos hasta ~20 bloques (antes 10). Sigue siendo una zona pequeña, sin mazmorra.
- `humanMade()` revisa ahora ±32 bloques (rejilla de 8) y aldeanos a 48; `areaLoaded` exige 34 bloques cargados; `DEN_ROAM` 32; aviso del Wagpig a 16 bloques (la embestida sigue a 8).
- `EcoSim` actualizado (49 OK): máx. 32 bloques, separación ≥65, 18-26 pisadas, 3+ marcas por guarida.
Nota: las frases anteriores sobre "radio ≤ 24" / "≤ 10" / "separación ≥ 49" quedan sustituidas por estas.

## Cuenta 5 (parte 3) - Revisión de calidad del ecosistema
Cambios (solo correcciones concretas; sin criaturas, sistemas ni bloques nuevos):
1. **Huellas coherentes.** Antes las huellas empezaban a 7 bloques del centro (sueltas, desconectadas del hueco, que mide ~4) y su posición saltaba al cambiar el rumbo. Ahora: dos rastros que nacen en el borde del hueco, avanzan paso a paso (2 bloques, alternando izquierda/derecha como una marcha, con ligera curva) y terminan en un árbol marcado. `Mark.arg` de `PAW` identifica el rastro (0/1). No se añadió ningún sistema de huellas: es el mismo `paw_mud` y la misma forma de guarida.
2. **Conexión rastro-sitio.** El barro de los árboles arañados ya no es una marca suelta: lo coloca `scratch()` al pie del tronco SOLO si encontró un tronco (antes quedaban charcos huérfanos). Los charcos de barro del Wagpig pasan a ser siempre de 2 bloques.
3. **No tocar obra humana.** Nuevo `humanMade()`: se descarta el sitio si hay un aldeano a ≤40 bloques o tablas/puertas/vallas/escaleras/losas/muros/camas/cultivos/velas/senderos/antorchas/cofres en una rejilla de superficie. Evita aldeas de taiga y casas de jugadores.
4. **Terreno y árboles.** Verificado por lectura de código: solo se sustituye la capa superior de tierra natural (etiqueta DIRT), nunca se excava; los bloques colocados exigen aire o plantas reemplazables; hojas/troncos/roca no se quitan; a lo sumo 2 troncos por árbol pasan a `clawed_log`, que está en el tag `logs` para que las hojas no se descompongan.
5. **Límites.** Un sitio por región de 128 bloques (24% de regiones antes del filtro de bioma), separación mínima medida 61 bloques > 48 (huellas no se solapan). Las regiones sin candidato ya no se guardan (-76% del archivo `sites.zes`); si la tabla llegara a MAX (40 000), las regiones no se reevalúan en bucle (conjunto temporal). El archivo se guarda al instante tras construir un sitio (un cierre brusco ya no puede repetir una región).
6. **Olor y Return by Death** (revisión): el olor sigue viniendo de `MabeastGoals.scentOf` -> `WitchModel.levelOf` (sin segundo sistema); cooldowns en ticks del servidor (el reloj del mundo se rebobina, el del servidor no); topes contando entidades vivas; silencio de 30 s tras cada ciclo nuevo; bloques en `BlockJournal.unrecorded`; `Rewind` no se modificó. No se encontraron duplicaciones posibles.
7. **Texturas.** Revisadas las 14 (32x32 RGB, sin canal alfa): corregidas 3 costuras de tileado (surco, estratos de roca, fisuras de corteza y degradado de musgo vertical); rocas y corteza ajustadas a una paleta más oscura, coherente con el bosque. Comprobación de recursos: `tools/check_ecosystem_resources.py` -> 12 bloques, 14 texturas, 0 problemas.
8. **APIs.** Sintaxis de los 6 archivos verificada con javac (solo parseo). `EntitySpawnReason.EVENT` sustituido por `COMMAND` (el que ya usa Rewind). Lista de símbolos aún sin verificar y qué probar si fallan: `COMPILAR_EN_PC.md`.
Pruebas: `EcoSim` 49 OK (+6 de coherencia de rastros); `MabeastSim`, `WitchSim`, `ForestSim`, `SiteSim` OK. Archivos del proyecto previos modificados respecto del ZIP recibido: solo docs, `fabric.mod.json`, lang (añadidos) y `mineable/pickaxe.json` (añadidos). No compilado ni probado en Minecraft.

## Cuenta 5 (parte 2) - Bloques y texturas originales del ecosistema
Los rastros ya no usan bloques de vanilla: 12 bloques propios (`ecosystem/EcoBlocks`) con 14 texturas 32x32 ORIGINALES generadas por `tools/art/gen_ecosystem_textures.py` (mismo método que `gen_sanctuary_textures.py`; determinista, Pillow+numpy).
- Bloques: `den_earth`, `den_trampled`, `den_hollow` (guaridas); `paw_mud` (huella en la cara superior), `wallow_mud`; `pig_furrow`, `pig_churned`, `boulder_rock`, `boulder_rock_mossy` (Wagpig); `nest_weave` (borde del nido), `black_feather` (alfombra, plumas y forro del nido); `clawed_log` (tronco arañado, con ejes x/y/z).
- Recursos nuevos por bloque: blockstate, modelo, `items/*.json`, loot table, nombres en en_us/es_es; tags `mineable/{axe,shovel,pickaxe,hoe}`.
- `clawed_log` se añade al tag `minecraft:logs` (data/minecraft/tags/block/logs.json) para que las hojas lo cuenten como tronco y no se descompongan.
- `EcosystemService` ahora coloca estos bloques; ya no usa podzol, barro, cobblestone, alfombras vanilla ni troncos pelados. Plantas (arbusto seco, musgo) siguen siendo vanilla.
- Los bloques están en la pestaña creativa "Bloques naturales".
- Verificación: script de coherencia (12 bloques con blockstate/modelo/ítem/loot/lang/texturas: 0 problemas) y vista previa de las texturas. Sin compilar ni ver en Minecraft. Riesgos de API: `CarpetBlock(Properties)`, `SoundType.MUD/ROOTED_DIRT`, `CreativeModeTabs.NATURAL_BLOCKS`. La alfombra de plumas es opaca (sin transparencia) a propósito.
- Para regenerar: `python3 tools/art/gen_ecosystem_textures.py src/main/resources/assets/mzcheckpoint/textures/block`.

## Verificación previa
Código real de Mabeasts presente: `mabeast/*` (Wolgarm, BlackWingedRat, Wagpig, reglas, objetivos, sonidos, registro y spawn por bioma), `client/mabeast/*`, `MabeastSim`. Registradas en `MabeastEntities` (entrypoint `main`). `WitchModel.levelOf` y `WitchService` existen; `MabeastGoals.scentOf` ya los usa. Pendientes de otras cuentas (texturas/sonidos) NO se tocaron. Compilación: no posible aquí.

## Funcionalidades
- **Guaridas de Wolgarm**: hueco de tierra pisada (podzol/tierra gruesa/raíces), lecho de musgo, tronco caído, arbustos secos, vegetación aplastada, 3 troncos arañados con barro, 2 rastros de huellas (barro alterno). Sin restos gráficos ni construcciones.
- **Nidos de rata**: cuenco irregular de hojas persistentes con musgo, sobre la copa de un árbol alto o el borde de un acantilado; plumas (alfombra negra suelta) y troncos arañados; sin destruir árboles ni roca (solo se ocupa aire).
- **Territorios de Wagpig** (radio ≤ 10): rocas desplazadas (1-2 bloques), cráteres de tierra enraizada, surcos, plantas aplastadas, charcos de barro.
- **Eventos** (por jugador y sitio, ~1 comprobación/s, probabilidad baja + cooldown + tope): aparición de manada/bandada/Wagpig cerca del sitio; aviso lejano (aullido / plumas y chillido); manada que patrulla su territorio; ratas que revolotean; Wagpig que advierte (bufido, polvo, se gira) y embiste si el jugador sigue dentro. Silencio tras arrancar el servidor, tras cada ciclo nuevo y entre eventos del mismo jugador (30 s).
- **Olor**: más probabilidad y alcance de los avisos (Wolgarm/rata), con olor ≥3 la manada se dirige al borde del territorio del jugador y se perciben partículas del rastro a ≤20 bloques. Wagpig no reacciona al olor (como ya estaba).
- **Protección futura**: `EcoProtection` (zonas registrables). Hoy: Santuario (radio bosque 150 + 32 + huella). Se comprueba al construir y en cada evento (sitio, jugador y punto de aparición).
- `/zeroeco` (admin/un jugador): estadísticas y sitios cercanos.

## Archivos nuevos
`ecosystem/{EcoModel,EcoRules,EcoSites,EcoProtection,EcosystemService}.java`, `tools/com/mzcheckpoint/ecosystem/EcoSim.java`.
## Archivos modificados
`src/main/resources/fabric.mod.json` (+1 entrypoint), `ESTADO_DEL_PROYECTO.md`, `CAMBIOS.md`, `MABEASTS.md`.

## Pruebas
`javac` + `EcoSim`: 43 OK (determinismo, densidad 24%, separación ≥49, especies por bioma, forma/radio de cada sitio, persistencia ZES1, protección, probabilidades/cooldowns). `MabeastSim`, `WitchSim`, `ForestSim` OK. `gradlew clean build`: NO ejecutado (wrapper sin red para Gradle 9.9.3; faltan `libs/*.jar`; además `gradlew.bat` es de Windows). Sin pruebas en Minecraft.

## Pendiente / riesgos
- Compilar: `.\gradlew.bat clean build` en Windows con red y los 2 JAR. Posibles errores de API en `EcosystemService` (lista en su Javadoc).
- Ver en juego: aspecto de rastros, que las alfombras negras se lean como plumas, que los nidos sigan la copa, densidad de sitios.
- Los sitios existen en regiones aún no visitadas; mundos antiguos los generan al explorar. Dos huellas de barro pueden caer en pasto (cosmético).
- Gemas de aldea: no implementadas; solo el gancho.

# Cuenta 6 - Cristales perimetrales de protección (2026-12-02)

**Revisión 4:** aparición a prueba de todo: `Mob#checkSpawnRules` en las tres Mabeasts + `CrystalService.spawnAllowed/blocksSpawn`. API sin verificar: `Mob#checkSpawnRules(LevelAccessor,EntitySpawnReason)` y los nombres de `EntitySpawnReason`. Prueba en juego pendiente.

**Revisión 3:** barrera dura contra cruces. `PerimeterGeometry.clampMove` + `CrystalService.guardMove` + `MabeastGoals.keepOut`, aplicado con un `move(MoverType,Vec3)` en Wolgarm, Wagpig y BlackWingedRat. `CrystalSim`: 1075 comprobaciones OK (2000 mobs simulados, 0 intrusiones). API sin verificar: `Entity#move(MoverType,Vec3)`, `Entity#getBbWidth`. Prueba en juego pendiente.

**Revisión 2:** el cristal ya no es un cubo: es una gema pequeña con propiedad `facing` (suelo/techo/paredes, como el cúmulo de amatista), `noOcclusion`, se rompe si pierde su soporte y es destruido por pistones. Nuevas APIs sin verificar: `BlockBehaviour#canSurvive`, `#updateShape(...,ScheduledTickAccess,...)`, `#getShape`, `BlockStateProperties.FACING`, `BlockPlaceContext#getClickedFace`, `PushReaction.DESTROY`. Recursos nuevos: `models/block/protection_crystal(_active).json` (geometría de gema), `models/item/protection_crystal.json`, `textures/item/protection_crystal.png`; blockstate de 12 variantes.

## Archivos nuevos
- `src/main/java/com/mzcheckpoint/crystal/`: `CrystalRules` (constantes: `MAX_SEGMENT`=32, `MIN_SEGMENT`=4, `MAX_ADJACENT_DY`=24, margen/empuje de huida), `CPos`, `Perimeter`, `PerimeterGeometry`, `PerimeterRegistry`, `CrystalCodec` (todo puro, sin Minecraft); `ProtectionCrystalBlock`, `CrystalBlocks`, `CrystalService` (juego).
- `tools/com/mzcheckpoint/crystal/CrystalSim.java`, `tools/art/gen_crystal_resources.py`, `CRISTALES.md`.
- Recursos: `textures/block/protection_crystal(.png|_active.png)`, `models/block/protection_crystal(_active).json`, `blockstates/protection_crystal.json`, `items/protection_crystal.json`, `data/mzcheckpoint/recipe/protection_crystal.json`, `data/mzcheckpoint/loot_table/blocks/protection_crystal.json`.

## Archivos modificados (mínimo)
- `fabric.mod.json`: +2 entrypoints main (`CrystalBlocks`, `CrystalService`).
- `lang/es_es.json`, `lang/en_us.json`: +2 claves (nombre y descripción).
- `data/minecraft/tags/block/mineable/pickaxe.json`: +1 valor.
- `mabeast/MabeastGoals.java`: +clase `AvoidPerimeter`; `nearest()` ignora jugadores dentro de una zona protegida.
- `mabeast/Wolgarm.java`, `Wagpig.java`, `BlackWingedRat.java`: +1 línea cada una (registrar `AvoidPerimeter`); `Wagpig.tick`: +1 línea (no volver a un hogar protegido).
- `mabeast/MabeastEntities.java`: las 3 reglas de aparición añaden `!CrystalService.isProtected(...)`.
- Sin tocar: Echidna, voces, Santuario, Jardín, barrera del Santuario, Return by Death, checkpoints, memorias, modelos/animaciones/sonidos/texturas de las Mabeasts.

## Compilación y pruebas
- `.\gradlew.bat clean build`: **no ejecutado** (sin red ni jars; `build.gradle` además exige `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` y `libs/mzcheckpoint-1.4.0-classes.jar`, ausentes del ZIP).
- Hecho: `javac` de las clases de juego (solo errores de símbolos de Minecraft, ninguno de sintaxis); `CrystalSim` 1069/1069 OK; `MabeastSim` OK.
- Cubierto por `CrystalSim` (pruebas 1-8, 12-15 del pliego, en lógica pura): 4/8/16/32 cristales en cualquier orden y con terreno irregular/tamaños impares; rechazo de incompletos (cada punto omitido, en cada nivel); rechazo de puntos corridos, fuera de línea, esquinas desalineadas, grupos sueltos; distancia máxima; interior/exterior sin radio; romper/reparar cada punto de cada nivel; mitades que no se activan; mejora/reducción/ampliación; varios perímetros superpuestos/cruzados/vecinos; persistencia (ida y vuelta, datos duplicados, líneas rotas, bandera activa manipulada); geometría de huida.
- **Pendiente en Minecraft (no probado):** 9-11 y 16 de las pruebas (protección real, rechazo/huida de Mabeasts, aldeanos, `/summon`), colocar/romper con eventos reales, persistencia con el mundo real, multijugador, aspecto/partículas/sonidos, receta, modelo con estados.
- APIs sin verificar (si falla la compilación, arreglo de una línea cada una): `BlockBehaviour#affectNeighborsAfterRemoval(BlockState,ServerLevel,BlockPos,boolean)` (1.21.5+), `#onPlace`, `#useWithoutItem`, `Block#animateTick`, `Item.Properties#component` + `ItemLore`, `PlayerBlockBreakEvents.AFTER`, `MinecraftServer#getAllLevels`, `ServerLevel#players`, `Level#hasChunkAt`, `PathNavigation#moveTo` (boolean), `ItemGroupEvents...FUNCTIONAL_BLOCKS`, formato de receta de 1.21.11 (`recipe/`, ingredientes como cadena).

## Limitaciones conocidas
- Un cristal pertenece a un solo perímetro; para reutilizar cristales de un perímetro incompleto en una estructura que no los contiene todos hay que romperlos y volver a colocarlos.
- Un perímetro incompleto deja un registro inactivo mientras queden cristales suyos (se borra al retirar todos).
- Si el jugador retira todos los cristales extra de un nivel superior, el perímetro baja de nivel automáticamente.
- Tolerancia de redondeo de ±<1 bloque en puntos intermedios y mínimo de 4 bloques por tramo (decisiones mías; ajustables en `CrystalRules`/`PerimeterGeometry`).
- Tras un cambio externo con el chunk descargado, el registro se corrige cuando la verificación cíclica llega a ese cristal (2 por tick, solo chunks cargados).
- Si una Mabeast queda dentro de un recinto cerrado sin camino, solo recibe un pequeño empuje; puede tardar en salir.
- No hay huevos de aparición ni logro/desbloqueo de receta en el libro (se puede craftear igual).

---

# Corrección Backup 15 - Echidna renderer (2026-12-02)

## Error corregido
`EchidnaModel.faceIndex` accedía a `s.entityId`, pero `EchidnaRenderer.State` no declaraba ese campo. Se agregó `public int entityId` al estado y se asigna en `extractRenderState` mediante `e.getId()`.

Esto conserva el desfase individual del parpadeo entre instancias de Echidna; no se eliminó ni simplificó la lógica de parpadeo. No se modificaron otros comportamientos del personaje ni sistemas existentes.

## Verificación
- Inspección del cambio: el campo se declara en el estado y se inicializa desde la entidad real durante la extracción de estado.
- `./gradlew clean build`: **no ejecutado hasta compilación**, porque Gradle Wrapper intentó descargar Gradle 9.9.3 y falló por falta de acceso a `services.gradle.org`.
- El ZIP no incluye `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` ni `libs/mzcheckpoint-1.4.0-classes.jar`; son dependencias declaradas como `compileOnly` en `build.gradle`.
- No se afirma compilación exitosa ni prueba dentro de Minecraft.

---

# Cambios sobre ZeroCheckpoint 2.0.0-cinematica_1

## Archivos modificados
- `src/main/java/com/mzcheckpoint/ZeroCheckpoint.java` - restauracion, guardado, estado entre mundos.
- `src/main/java/com/mzcheckpoint/CheckpointPolicy.java` - NUEVO, regla pura de seleccion de checkpoint.
- `src/main/java/com/mzcheckpoint/DeathLog.java` - se quita `Result.started` (ya no se usa).
- `src/main/java/com/mzcheckpoint/BlockJournal.java` - `reset()`.
- `src/main/java/com/mzcheckpoint/client/cinematic/CinematicTiming.java` - curva de exposicion y proporciones del video.
- `src/main/java/com/mzcheckpoint/client/cinematic/MemorySelector.java` - ritmo de cortes del video.
- `src/main/java/com/mzcheckpoint/client/ReviveFilter.java` - vineta, tintes por fase, brillo de la meseta.
- `CINEMATICA.md`, `CAMBIOS.md`, `tools/` (pruebas sin Minecraft).

No se tocaron: maquina de estados, escena final, parpadeo, camara, audio, mixins, compat con Respawn Recap,
`MemoryReel`, `ReviveCinematic`, grabadora de capturas, ni las clases precompiladas de `resources/`.

## Pruebas sin Minecraft (Java 21)
    javac -d /tmp/sim src/main/java/com/mzcheckpoint/DeathLog.java src/main/java/com/mzcheckpoint/CheckpointPolicy.java tools/com/mzcheckpoint/CheckpointSim.java
    java -cp /tmp/sim com.mzcheckpoint.CheckpointSim
    javac -d /tmp/tl -sourcepath src/main/java tools/com/mzcheckpoint/client/cinematic/TimelineCheck.java
    java -cp /tmp/tl com.mzcheckpoint.client.cinematic.TimelineCheck

---
# Etapa 2 - memorias y registro de ciclos

## Creados
- `memory/MemoryBook, MemoryEntry, CycleRecord, MemoryType, CycleResult` - modelo (Java puro, todo acotado).
- `memory/MemoryCodec, MemoryStore` - formato de texto versionado (`ZCM1`), guardado atomico, archivo danado -> `.corrupt`.
- `memory/MemoryKeys` - limpieza de ids.
- `memory/MemoryService` - pegamento con Fabric (solo escucha eventos).
- `tools/com/mzcheckpoint/memory/MemorySim.java` - pruebas (166 comprobaciones).
- `AUDITORIA.md`.

## Modificados
- `src/main/resources/fabric.mod.json` - segundo entrypoint `main`: `com.mzcheckpoint.memory.MemoryService`.

## Que registra
Ciclo por vida (id, inicio/fin, dimension, posicion del checkpoint al volver, posicion de muerte, causa, resultado, eventos, memorias nuevas), memorias unicas (lugar: dimension/bioma/zona de muerte; criatura que mato; tipo de muerte) y totales (muertes, ciclos, checkpoints usados). Archivo: `<mundo>/mzcheckpoint/memories/<uuid>.zcm`.
Limites: 100 ciclos detallados, 1000 memorias, 24 eventos/ciclo, 96 caracteres por texto (los totales no se pierden al recortar).

## Pruebas
    M=src/main/java/com/mzcheckpoint/memory
    javac -d /tmp/mem $M/{MemoryType,CycleResult,MemoryEntry,CycleRecord,MemoryBook,MemoryCodec,MemoryStore,MemoryKeys}.java tools/com/mzcheckpoint/memory/MemorySim.java
    java -cp /tmp/mem com.mzcheckpoint.memory.MemorySim

---
# Etapa 3 - presencia y olor de la Bruja

## Creados
- `witch/WitchModel.java` - reglas puras (niveles, ganancia, probabilidades, enfriamientos, silueta). 
- `witch/WitchService.java` - efectos y reacciones en el servidor (solo particulas/sonidos/efectos de vanilla) + comando `/zerowitch`.
- `tools/com/mzcheckpoint/witch/WitchSim.java` - 27 comprobaciones.

## Modificados
- `memory/MemoryBook` (+olor 0..1000), `memory/MemoryCodec` (linea `w`, compatible con archivos de la Etapa 2), `memory/MemoryService` (suma olor al morir), `fabric.mod.json` (entrypoint `WitchService`).

## Reglas
Olor: +60 por muerte, +40 si el ciclo duro menos de 3 min, -5 por minuto vivo. Niveles 0-4 en 0/150/400/700/900.
Nivel 1 susurros; 2 pulsos de oscuridad, sombra periferica y monstruos que detectan de mas lejos; 3 sombra en lugar visitado, mensajes tenues y animales que se alejan; 4 mas frecuente.
Justicia: nada en nivel 0, 30 s de calma tras volver, enfriamiento (10/7/5/3,5 min), maximo 6 por ciclo, nada con menos de 3 corazones.
Los eventos descubiertos quedan como memorias (`EVENT`) y en el ciclo.

## Comandos de prueba (solo un jugador / LAN)
`/zerowitch status` | `/zerowitch scent <0-1000>` | `/zerowitch event whisper|pulse|near|visited|message`

## Pendiente de esta etapa
Sonidos propios y texturas (hoy: vanilla). Configuracion (Etapa 8). Sombra visible para todos los jugadores cercanos, no solo para uno.

---
# Etapa 4 - puntos de divergencia y decisiones

## Creados
- `divergence/DivergenceRules.java` - puntos, opciones, resultados y reglas (puro).
- `divergence/DivergenceService.java` - detecta las acciones y aplica los resultados (servidor).
- `tools/com/mzcheckpoint/divergence/DivergenceSim.java` - 33 comprobaciones.

## Modificados
- `memory/MemoryBook` (decisiones, banderas de camino, divergencias, `previousDeath()`), `memory/MemoryCodec` (lineas `d`, `f`, `v`; compatible con archivos anteriores), `memory/MemoryService` (llama a `beforeDeath`), `fabric.mod.json`.

## Puntos de divergencia
| Punto | Opcion A | Opcion B |
|---|---|---|
| `villager_gift` | click derecho a un aldeano con comida (se entrega 1): heroe de la aldea 3 min | click derecho con espada/hacha: se asustan, olor +15 |
| `wild_animal` | matar un animal: olor +25 | alimentar un animal: olor -25 |
| `death_echo` | llegar a 6 bloques del lugar de la muerte anterior: monstruos cercanos brillan 10 s | morir (tras >60 s) sin haberte acercado: sin efecto |
Una decision por punto y ciclo. Si difiere de la del ciclo anterior (CHANGED): resultado alternativo (heroe 6 min y olor -20; olor +25; +35; -40; brillo 20 s), particulas y cuenta como divergencia. Conocer ambas opciones de un punto desbloquea la memoria secreta `secret:both:<punto>`.
El eco solo existe si el lugar de la muerte esta a 20+ bloques del checkpoint de este ciclo y en la misma dimension; una columna tenue de almas lo insinua a menos de 48 bloques.
Comando: `/zerodivergence status`.

---
# Etapa 5 - Santuario de Memorias y lineas temporales

## Creados
- `sanctuary/SanctuarySnapshot` - copia acotada y de solo lectura del libro (40 ciclos, 80 decisiones, 150 memorias, <= 30000 caracteres); texto con formato propio, la lectura nunca lanza excepciones.
- `sanctuary/SanctuaryModel` - arma el snapshot desde `MemoryBook` (solo lee) y calcula la distorsion segun el olor.
- `sanctuary/SanctuaryText` - todo el texto que muestra la pantalla (puro, probado).
- `sanctuary/SanctuaryPayload` (S2C) y `sanctuary/SanctuaryService` - comando `/zerosanctuary`.
- `client/sanctuary/SanctuaryClient` y `SanctuaryScreen` - la pantalla. No abre durante la cinematica.
- `tools/com/mzcheckpoint/sanctuary/SanctuarySim.java` - 47 comprobaciones.

## Modificados
- `fabric.mod.json` - entrypoints `SanctuaryService` (main) y `SanctuaryClient` (client). Nada mas.

## Pantalla
Tres pestanas: **Lineas** (espina temporal con un nodo por ciclo, rama dorada en los ciclos que tomaron otro camino, detalle del ciclo elegido), **Divergencias** (por punto: opciones tomadas, secreto, y una fila de celdas por ciclo para comparar resultados) y **Recuerdos** (por tipo, secretos en dorado).
Con olor > 0 aparece bruma violeta, la espina se dobla y algunos textos tienen un eco violeta; todo crece con el nivel.
Controles: botones Anterior/Siguiente o rueda del mouse (Lineas), rueda (Recuerdos), Esc o Cerrar.
Sin tecla asignada por ahora (evita tocar la API de teclas sin poder compilar): se abre con `/zerosanctuary`.

## Pruebas
    javac -d /tmp/s -sourcepath src/main/java tools/com/mzcheckpoint/sanctuary/SanctuarySim.java
    java -cp /tmp/s com.mzcheckpoint.sanctuary.SanctuarySim

---
# Etapa 6.1 - Progresion y estado del Santuario fisico

## Creados (`realm/`)
- `RealmConfig` (requisitos, limitados, por defecto si faltan/estan mal), `RealmRules` (fases NONE/SIGNS/HINTS/REACTION/WORTHY desde el `MemoryBook`, solo lectura), `RealmProgress` (estado por jugador: fase que nunca baja, barrera, puerta, visitas al Jardin, tes, punto de regreso, banderas; formato `ZCP1`), `RealmStore` (un archivo por jugador, guardado atomico, `.corrupt`), `RealmService` (servidor: carga/guarda, evalua cada 5 s, `/zerorealm status|phase <n>`).
- `tools/com/mzcheckpoint/realm/RealmSim.java` - 35 comprobaciones.
- Configuracion: `config/mzcheckpoint-sanctuary.properties` (se crea sola).
- Archivos por jugador: `<mundo>/mzcheckpoint/realm/<uuid>.zcp`.

## Modificados
- `fabric.mod.json` (entrypoint `RealmService`). Nada mas.

## Requisitos por defecto
SIGNS: 1 muerte | HINTS: 5 muertes y 3 lugares | REACTION: 10 muertes y olor 2 | WORTHY: ademas 1 divergencia y 1 secreto.

## Pruebas
    javac -d /tmp/r -sourcepath src/main/java tools/com/mzcheckpoint/realm/RealmSim.java
    java -cp /tmp/r com.mzcheckpoint.realm.RealmSim

---
# Etapa 6.2 - Barrera y senales

## Creados (`barrier/`)
- `BarrierGeometry` (cilindro, 24 pilares, empuje radial SIEMPRE hacia fuera, brujula), `SanctuaryLocation` (centro desde la semilla, 1800-3000 bloques del origen, alineado a 16; pilares colocados; formato `ZCL1` en `<mundo>/mzcheckpoint/realm/location.zcl`), `PushLimiter` (contra bucles: normal -> margen ancho -> pausa 10 s), `SignsModel` (senales por fase), `BarrierService` (servidor: rechazo, bienvenida, brillo, senales, pilares, bloque `mzcheckpoint:carved_pillar`).
- Assets: blockstate, modelo, item, 2 texturas 16x16 (generadas), lang en/es. Bloque indestructible en supervivencia; /give mzcheckpoint:carved_pillar.
- `tools/com/mzcheckpoint/barrier/BarrierSim.java` - 25 comprobaciones.

## Modificados
- `fabric.mod.json` (entrypoint `BarrierService`).
- `BlockJournal`: nuevo `unrecorded(Runnable)`; los pilares (y la estructura de 6.3) NO entran al diario, asi la muerte no los deshace.

## Comportamiento
- Autorizado = fase WORTHY (guardada por jugador, nunca baja). Sin permiso, dentro del circulo -> teletransporte radial a 1.5 bloques fuera + cortina violeta + sonido + mensaje en barra. Con permiso: pasa, destello blanco + campanilla, `passBarrier()` una vez.
- Espectadores exentos. Solo overworld. Pasajeros se bajan. Servidor decide todo.
- Senales segun la fase de CADA jugador: SIGNS susurros/ceniza raros; HINTS ceniza que se inclina hacia el centro y un texto con rumbo (bandera `hint:direction`); REACTION cortina y pulsos en pilares a 40 bloques; WORTHY brillo calmo.
- Pilares: 3x3 base, fuste 1x1, capitel 3x3, 10 de alto; solo reemplazan aire/reemplazables; cada pilar una sola vez (guardado).
- Debug (un jugador): `/zerobarrier info`, `/zerobarrier tp` (a 8 bloques fuera). Con `/zerorealm phase 4` se prueba el paso.

## Pruebas
    javac -d /tmp/b -sourcepath src/main/java:tools tools/com/mzcheckpoint/barrier/BarrierSim.java
    java -cp /tmp/b com.mzcheckpoint.barrier.BarrierSim

---
# Etapa 6.2b - /zerorealm reset

## Problema
La fase solo sube y se recalculaba cada 5 s desde el MemoryBook; ademas `barrierCrossed` quedaba guardado. Bajar la fase no bastaba: con las muertes viejas volvia a WORTHY en segundos.

## Cambios
- `RealmProgress`: `resetProgress(MemoryBook)` borra SOLO el progreso del Santuario (fase, cruce, puerta, visitas al Jardin, tes, banderas, punto de regreso) y guarda una LINEA BASE (muertes, divergencias, ciclo y los lugares/secretos del ciclo actual). Formato `ZCP1` ampliado con lineas `b` y `bi` (archivos viejos se leen igual). El MemoryBook solo se lee.
- `RealmRules.Stats.of(book, progress)`: con linea base solo cuenta lo ganado DESPUES del reinicio (muertes, lugares, secretos, divergencias; nunca negativo). El olor sigue absoluto: es un estado de otro sistema, no un contador. Sin reinicio, igual que antes.
- `RealmRules.mayCross(progress)`: unica regla de la barrera; `BarrierService` la usa (antes `phase == WORTHY` en linea).
- `RealmService`: `/zerorealm reset` (progreso propio: un jugador o admin) y `/zerorealm reset <jugador>` (solo admin; el jugador lo resuelve el juego, online, sin parsear UUID). Guarda en disco en el acto. `/zerorealm status` muestra reinicios y requisitos desde el ultimo. Chequeo de admin aislado en `isAdmin(...)`.
- NO toca: muertes, checkpoints, memorias, divergencias, secretos, olor, Return by Death, bosque, pilares, ubicacion.

## Pruebas (logica pura; NO es una prueba dentro de Minecraft)
    javac -d /tmp/rs -sourcepath src/main/java:tools tools/com/mzcheckpoint/realm/RealmResetSim.java
    java -cp /tmp/rs com.mzcheckpoint.realm.RealmResetSim      # 33 comprobaciones
Cubre: desbloquear, cruzar, reiniciar, rechazo, 20 comprobaciones sin re-desbloqueo, guardar/recargar (RealmStore nuevo), volver a cumplir requisitos, secreto viejo que no cuenta, libro intacto, otro jugador intacto, reinicio doble, libro nulo, 30 ciclos con reinicios.

## Prueba en el juego (pendiente)
/zerorealm phase 4 -> /zerobarrier tp -> caminar adentro (pasa) -> /zerorealm reset -> /zerobarrier info (fase NONE, cruzo false) -> caminar adentro (rechaza) -> salir y entrar (sigue bloqueada) -> /zerorealm status (muestra lo que falta) -> morir/cumplir otra vez o /zerorealm phase 4.

---
# Etapa 6.3a - Validacion del terreno del Santuario

- `SiteRules` (puro): evalua una grilla de 16 bloques sobre el circulo de la barrera + 16 de margen: sin agua encima (superficie vs fondo), sin quedar bajo el nivel del mar, desnivel <= 28, sin cimas (y > 190), media >= mar + 2. Da una penalizacion para elegir el menos malo.
- `SanctuaryLocation.candidate(seed, i)`: candidato 0 = el de 6.2; los demas se reparten por angulo aureo, siempre a 1800-3000 del origen. Nuevo `v` en `location.zcl` (validada, intento, penalizacion). Archivos de 6.2 con pilares puestos quedan validados (no se mueve lo ya construido); sin pilares se validan al cargar.
- `BarrierService.validateSite`: muestrea el generador (`getBaseHeight`, sin cargar chunks), hasta 48 candidatos; si ninguno es apto usa el menos malo y lo registra en el log. Si el muestreo falla, reintenta en el proximo inicio. `/zerobarrier info` muestra validada/intento.
- Pendiente: el spawn real no se consulta (se usa el origen como referencia); validar en juego en varias semillas.
- Prueba: `javac -d /tmp/ss -sourcepath src/main/java:tools tools/com/mzcheckpoint/barrier/SiteSim.java && java -cp /tmp/ss com.mzcheckpoint.barrier.SiteSim` (18).

---
# Etapa 6.3b - Bosque oscuro

## Creados (`forest/`)
- `ForestModel` (puro): arboles deterministicos por semilla, 1 candidato con jitter por celda de 6x6 (separacion garantizada entre chunks, cada arbol pertenece a un solo chunk). Anillos: claro central <30 sin arboles; arboleda rala hasta la barrera (48); denso hasta 110; se aclara hasta 150. Sin arboles a 4 bloques de un pilar. Suelo en parches 5x5 (podzol / tierra gruesa / musgo) y plantas (helecho, arbusto seco, alfombra de musgo). ~12% de arboles muertos (sin hojas).
- `ForestDone` (puro): chunks ya hechos, formato `ZCF1` en `<mundo>/mzcheckpoint/realm/forest.zcf`.
- `ForestService` (servidor, entrypoint nuevo en fabric.mod.json): cada 2 s, por jugador, UN chunk cercano (<=4) aun no hecho y con sus 8 vecinos cargados. Todo dentro de `BlockJournal.unrecorded` (la muerte no lo deshace). Solo reemplaza aire/reemplazables/hojas; salta agua, lava y suelo no apto. Arboles: tronco de roble oscuro que se desvia cada 3-5 bloques, 2-5 ramas, raices sobre y bajo el suelo, copa irregular con hojas PERSISTENTES. Ambiente: ceniza y sonidos muy suaves solo cerca del jugador.
- No toca la generacion del mundo: se agrega sobre el terreno ya generado.

## Pendiente / limites conocidos
- Niebla e iluminacion "de bioma" (color de niebla, cielo) requieren un bioma propio: NO se hizo todavia porque el formato JSON de biomas de 1.21.11 cambio y un JSON invalido impide abrir el mundo. Hace falta una copia de `data/minecraft/worldgen/biome/dark_forest.json` del jar de 1.21.11 para partir de un formato real.
- Sonidos propios (ogg) y particulas propias: pendiente de assets.
- Arboles vanilla preexistentes se mezclan con los nuevos.

## Pruebas
    javac -d /tmp/fs -sourcepath src/main/java:tools tools/com/mzcheckpoint/forest/ForestSim.java && java -cp /tmp/fs com.mzcheckpoint.forest.ForestSim   # 18, logica pura
En el juego: /zerobarrier tp (queda a 8 bloques de la barrera, ya en la arboleda), esperar unos segundos, mirar alrededor y volar para ver el bosque generarse por chunks; morir y comprobar que sigue; salir y entrar.

## 6.3b-fix: el bosque aparecia muy lento
Antes: 1 chunk por jugador cada 2 s y solo hasta 4 chunks de distancia -> los arboles aparecian a la cara. Ahora: cada 2 ticks, hasta 12 chunks (toda la distancia de renderizado habitual), los mas cercanos primero, tantos como entren en un presupuesto de 8 ms por tick (siempre al menos uno). Si aun se ve aparecer cerca, subir `BUDGET_NANOS` o bajar la distancia de renderizado; si hay tirones, bajar `BUDGET_NANOS`.

---
# Etapa 6.3c - Santuario fisico

## Creados (`structure/`)
- `SanctuaryPlan` (puro, determinista): plano por columnas (lx, lz) de 37x37, 30 capas (-14..15). Muro exterior (anillo 18, almenas, tramos caidos, puerta sur de 3x4, nicho norte de la futura Puerta al Jardin con marco cincelado); alas: norte = salon del archivo (atril en (0,-16), columnas, techo), sur = pasillo de entrada + salas laterales (la sudeste sellada con rejas), este = sala del te SELLADA (reservada para Echidna, rejas) + 2 salas, oeste = biblioteca abierta + 2 salas; 4 patios de esquina (musgo, bancos, azaleas); galeria techada (8-10), colonnade (7, columnas de calcita y arcos) y claustro central con jardin de musgo/helechos/azaleas/arbustos secos y fuente con agua y farol. Ladrillos de piedra / musgosos / agrietados / cincelados (inscripciones), calcita, ceniza (alfombra gris), telaranas, faroles colgantes solo bajo techo, tejas de techo caidas. Anclas: atril, puerta al Jardin, sala del te, entrada.
- `StructureState` (puro): altura del piso (se fija UNA vez) y chunks ya construidos; formato `ZCS1` en `<mundo>/mzcheckpoint/realm/structure.zcs`.
- `StructureService` (servidor, entrypoint nuevo): decide el piso (mediana del terreno del generador, sin cargar chunks), y construye cada chunk de la huella (9 chunks aprox.) cuando esta cargado y hay un jugador a <160 bloques, dentro de un presupuesto de 10 ms por tick. Despeja lo que haya sobre el piso dentro de la huella (arboles incluidos) y rellena huecos debajo (cimientos). Todo en `BlockJournal.unrecorded`. Anclas publicas `lecternPos()`, `gardenGatePos()`, `teaRoomPos()`. Debug (un jugador): `/zerosanctuary info`, `/zerosanctuary tp` (frente a la puerta sur).

## Pendiente de esta etapa
- Atril: ya esta el bloque LECTERN de vanilla; falta que al usarlo abra el registro de memorias (siguiente paso).
- Puerta al Jardin: por ahora relleno de basalto liso (`GATE_FILL`) en el nicho; se reemplaza por el bloque/animacion propios en 6.4.
- Sala del te: sellada; se abre en 6.5.
- Sin iluminacion exterior ni niebla (bioma propio pendiente).

## Pruebas
    javac -d /tmp/st -sourcepath src/main/java:tools tools/com/mzcheckpoint/structure/StructureSim.java && java -cp /tmp/st com.mzcheckpoint.structure.StructureSim   # 26, logica pura
Incluye recorrido por BFS desde la puerta sur: atril, Puerta al Jardin, patios y salas accesibles; sala del te y sala sudeste selladas; 60 semillas con ruinas distintas. NO prueba como se ve ni la colocacion real.
En el juego: acercarse al Santuario (el bosque ya rodea), `/zerosanctuary info`, `/zerosanctuary tp`, recorrerlo; morir y comprobar que sigue; salir y entrar.

---
# Etapa 6.4 - Registro de Memorias en el atril (Backup 09)

## Creados
- `sanctuary/RegistryBook.java` - contenido de cada capitulo a partir de un `SanctuarySnapshot` (puro). No inventa nada: un capitulo sin datos lo dice.
- `sanctuary/RegistryPager.java` - maquetacion en paginas (ajuste de palabras, titulos sin huerfanos, sin hueco arriba). Puro: recibe la funcion de ancho de texto.
- `tools/com/mzcheckpoint/sanctuary/RegistrySim.java` - 59 comprobaciones.

## Modificados
- `sanctuary/SanctuaryService.java` - interaccion fisica con el atril (validada en el servidor), `openFor(ServerPlayer)` con enfriamiento de 10 ticks,
  proteccion del atril contra rotura en supervivencia, `/zerosanctuary` restringido a un jugador/admins.
- `client/sanctuary/SanctuaryScreen.java` - reescrita: libro de dos paginas, marcadores, friso de marcas, ornamentos dorados, ceniza, brillo de vela,
  paso de pagina y aparicion suave; la Bruja mancha el papel y hace vacilar la tinta. Botones de Minecraft solo como zonas de clic invisibles.

## No se tocaron
`StructureService`/`SanctuaryPlan` (el atril fisico sigue igual), bosque, barrera, `RealmService`, `MemoryBook`/`MemoryCodec`, cinematica, Recap, `BlockJournal`.
`SanctuaryModel`, `SanctuarySnapshot`, `SanctuaryText`, `SanctuaryPayload` y `SanctuaryClient` quedan como estaban (Etapa 5).

## Capitulos
Ciclos (con columna vertebral y ramas doradas) | Muertes (causas y cronologia) | Recuerdos (criaturas, objetos, sucesos) | Decisiones (resumen y registro)
Divergencias (cuadricula por ciclo, desvios con "antes/ahora") | Secretos (los descubiertos; los ocultos solo como ???) | Lugares (dimensiones, biomas, donde caiste)
La Bruja (medidor de olor con los 4 umbrales y senales percibidas).

## Pruebas
    javac -d /tmp/r -sourcepath src/main/java tools/com/mzcheckpoint/sanctuary/RegistrySim.java && java -cp /tmp/r com.mzcheckpoint.sanctuary.RegistrySim
Las 13 baterias de tools/ se re-ejecutaron: 0 fallos. La pantalla se comprobo ademas contra stubs de Minecraft (tipos y render a imagen); eso NO prueba las APIs reales.

---
# Backup 10 - Etapa 9.8 (muestra visual)
Creados: `structure/SanctuaryBlocks.java`, `tools/art/gen_sanctuary_textures.py`, 8 PNG `textures/block/sanctuary_*.png`, 7 blockstates/items/models, 7 loot tables (`data/mzcheckpoint/loot_table/blocks`), `data/minecraft/tags/block/mineable/pickaxe.json`.
Modificados: `fabric.mod.json` (entrypoint SanctuaryBlocks), `StructureService.java` (solo comando `/zerosanctuary swatch` + `placeSwatch`), lang en_us/es_es, docs de estado.
No tocados: plano, dimensiones, ubicacion, bosque, barrera, progreso, atril, cinematica.
Comprobado: JSON valido y referencias cruzadas completas (script); pruebas puras previas OK. No compilado ni probado en Minecraft.
Regenerar texturas: `python3 tools/art/gen_sanctuary_textures.py src/main/resources/assets/mzcheckpoint/textures/block`

---
# Backup 11 - Rediseño del Santuario (templo escalonado)
Reescritos: `structure/SanctuaryPlan.java` (plano v2), `structure/StructureState.java` (ZCS2 + migracion), `structure/StructureService.java` (`stateOf` con bloques propios, `def()`), `tools/.../StructureSim.java`, `tools/art/gen_sanctuary_textures.py` (paleta gris-azulada + musgo, 2 texturas nuevas).
Nuevos bloques: `sanctuary_overgrown_stone`, `sanctuary_vine_relief`, `sanctuary_overgrown_stairs` (3 modelos de escalera + blockstate de 40 variantes, tag `minecraft:stairs`). Total: 10 bloques, 10 texturas PNG propias de 32x32 (+ las 2 antiguas de 16x16 de la barrera).
Reemplazo vanilla -> propio: stone_bricks/mossy/cracked/chiseled -> `sanctuary_bricks/mossy_stone/cracked_stone/carved_stone`; calcita -> `sanctuary_pillar`/`sanctuary_tiles`; losas y fundacion -> propios; musgo denso -> `sanctuary_overgrown_stone`.
Pruebas: 13 baterias puras OK (StructureSim 29). No compilado. No probado en Minecraft.

---
# Backup 12 - Catalogo de bloques
Nuevos: `tools/art/gen_catalog_resources.py`; texturas `sanctuary_cornice/window_grille/inscription`; 18 bloques (escaleras/losas/muros de 4 familias, losa y muro musgosos, moldura, reja, inscripcion) con modelos, blockstates (muros multipart, escaleras 40 variantes, losas bottom/top/double), items, loot (losa doble = 2), lang en/es, tags `pickaxe/stairs/slabs/walls`.
Modificado: `SanctuaryBlocks.java` (registro de catalogo). El plano y el aspecto del templo no cambian.

---
# Backup 13 - Puerta al Jardin
Nuevos: `GardenGateBlock`, `GardenGateService`, 4 texturas, modelos/blockstate `sanctuary_garden_gate`, lang. Modificados: `StructureService.stateOf` (GATE_FILL), `fabric.mod.json`, `gen_sanctuary_textures.py`.

---
# Backup 14 - Jardin de los Recuerdos
## Creados
- `garden/GardenPlan, GardenBlocks, GardenService, EchidnaPrep`, `client/GardenClient`, `data/mzcheckpoint/dimension/garden.json`.
- 8 bloques `garden_*` (texturas, modelos, blockstates, items, lang en/es), `tools/art/gen_garden_resources.py`, `tools/com/mzcheckpoint/garden/GardenPlanSim.java`.
## Modificados
- `structure/GardenGateService`: `onEnter` ahora es `GardenService::enter` (se elimina el mensaje temporal). El resto de la puerta no cambia.
- `fabric.mod.json`: entrypoints `GardenBlocks`, `GardenService` (main) y `GardenClient` (client). `lang/en_us.json` y `es_es.json`: 8 claves nuevas.
## Pruebas
    javac -d /tmp/gp src/main/java/com/mzcheckpoint/garden/GardenPlan.java tools/com/mzcheckpoint/garden/GardenPlanSim.java && java -cp /tmp/gp com.mzcheckpoint.garden.GardenPlanSim
    python3 tools/art/gen_garden_resources.py .
No se tocaron: cinematica, Return by Death, checkpoints, memorias, divergencias, progreso, barrera, bosque, plano del Santuario, atril, puerta (salvo el gancho).
- Backup 14 (correccion): import de BlockRenderLayerMap -> net.fabricmc.fabric.api.client.rendering.v1 (GardenClient).

---
# Backup 15 - Echidna y la primera ceremonia del te
## Creados
- `echidna/EchidnaLayout` (geometria + UV, fuente unica), `EchidnaDialogue` (14 nodos), `CeremonyScript` (maquina pura), `TeaCeremony` (servidor), `EchidnaEntity`, `EchidnaEntities`.
- `client/echidna/EchidnaModel`, `EchidnaRenderer`, `EchidnaClient`.
- `assets/mzcheckpoint/textures/entity/echidna.png` (512x512), `tools/art/gen_echidna_texture.py`, `tools/com/mzcheckpoint/echidna/EchidnaSim.java`, `reference/echidna/*` (atlas, faces y las imagenes de referencia originales).
## Modificados
- `garden/GardenService` (3 puntos: clic en silla, `leave`, `stageOf/setStage`), `garden/EchidnaPrep` (comentarios), `fabric.mod.json`, `lang/en_us.json`, `lang/es_es.json`, `ESTADO_DEL_PROYECTO.md`, este archivo.
## Cambios respecto a los 3 Java parciales del chat anterior (que estaban cortados)
- Se conservan constantes, firmas, IDs, tipos y las lineas de dialogo ya escritas (solo se les anadieron tildes). `EchidnaEntity`: hitbox 0.65x1.6 -> 0.65x1.85 (el modelo mide 1.875). `Ctx` gana un campo `divergences` al final.
## Pruebas
    javac -encoding UTF-8 -d /tmp/es src/main/java/com/mzcheckpoint/echidna/{EchidnaLayout,EchidnaDialogue,CeremonyScript}.java tools/com/mzcheckpoint/echidna/EchidnaSim.java
    java -cp /tmp/es com.mzcheckpoint.echidna.EchidnaSim /tmp/layout.json
    python3 tools/art/gen_echidna_texture.py /tmp/layout.json reference/echidna/faces.png src/main/resources/assets/mzcheckpoint/textures/entity/echidna.png
(La textura se regenera cada vez que cambia el layout.)


## Voces de Echidna (57 audios)
- Nuevo: `echidna/VoiceTimings.java` (duración real de cada clip en ticks; `PLAY_DYNAMIC=false`), `echidna/EchidnaVoice.java` (registro de eventos y envío del sonido **solo al jugador de la ceremonia** vía paquete; `stop` al irse/terminar/reemplazar sesión).
- `EchidnaDialogue.Beat`: campo `voice` (constructor de 5 args conservado). `hold()` = max(lectura, duración del clip + 12 ticks): nunca se solapan dos clips, sin pausas fijas. Textos y lógica sin cambios.
- `TeaCeremony`: `EchidnaVoice.init()`, reproducción en `beat()` tras el subtítulo, `silence()` en `end()`/`release()`/reemplazo de sesión.
- Las 6 líneas con valor dinámico ahora SÍ suenan (`PLAY_DYNAMIC=true`); sus subtítulos aún muestran el texto original con variable y deben igualarse a lo que dicen los audios.
- Recursos: 57 OGG en `sounds/echidna/{ceremony,future}/`, claves en `sounds.json`.
- Verificado: EchidnaSim 0 fallas; todas las referencias Java↔OGG↔sounds.json coinciden. **No compilado con Gradle** (sin red) ni probado en Minecraft.

- `echidna_pour_02` integrado (variante `introDone` del nodo `pour`).

## Modelo clásico tipo Alex (skin Slim)
- `EchidnaModel.java` reescrito: solo cuboides vanilla (cabeza, torso, brazos de 3 px, piernas) + capas exteriores (hat/jacket/sleeves/pants) inflados 0,25/0,5. UV estándar de la skin 64x64, sin modificar sus píxeles.
- Textura `echidna.png` ahora 64x80: skin intacta arriba + 5 caras de expresión (copias de la cara de la skin con unos pocos píxeles cambiados: boca, párpados, ceja) + colores planos para taza/tetera. Anterior en `reference/echidna/echidna_modelo_anterior.png`.
- Animaciones por rotación de cuboides rígidos: sentarse (piernas pose "montado" vanilla), saludo, sorbo, pensar, inclinarse, asentir, servir, respiración, giro de cabeza, parpadeo y expresiones. Sin codos: el brazo rígido se levanta entero.
- Se pierden las partes sin UV en la skin (falda, mechones, solapas, antebrazos): el cabello/vestido son los de las capas de la skin. `EchidnaLayout`/`EchidnaSim` quedan como código del modelo viejo (sin uso en el cliente).
- No verificado visualmente ni compilado: ajustar ángulos de brazo (sorbo/servir) en juego.

- Pelo trasero: cubo `hair` hijo de la cabeza (textura 64x96; píxeles copiados de la capa espalda del torso y borrados allí) para que gire con la cabeza.

## Ecosistema de Mabeasts (ver MABEASTS.md)
Wolgarm, Rata de Alas Negras y Wagpig: entidades, IA, aparición natural en bosques del Overworld, modelos cúbicos, texturas y sonidos propios, integración con el olor existente. Sin cambios en Echidna, Santuario, Jardín, checkpoints, Rewind, memorias ni ForestModel. Backup previo: `BACKUP_ZeroCheckpoint_v4_pre_mabeasts.zip`. Sin compilar ni probar en juego.

## Mesa de Echidna
`GardenPlan.TABLE_DZ = 1`: mesa, juego de té, poste y sombrilla movidos 1 bloque al sur; las sillas no se mueven. `VERSION` 2 hace que el Jardín se reconstruya al entrar (progreso y memorias intactos). GardenPlanSim: 16 OK.

## v7 — Cabeza duplicada de Echidna + errores de compilación de Mabeasts
**Causa real:** el cubo `hair` (tabla de pelo 8x12x1) añadido en v4 era hijo de `head` y colgaba 6 px por debajo del pivote del cuello; al girar la cabeza esa tabla, tan ancha como la cabeza, asomaba bajo el mentón como una segunda cabeza. No había segunda instancia del modelo, ni otra capa de renderer, ni cabeza heredada (EchidnaRenderer: un solo `EchidnaModel`, una sola textura).
**Corrección (`EchidnaModel.java`):** el pelo trasero se divide en `hair_top` (6 px por encima del cuello, hijo de la cabeza, rígido con ella) y `hair_low` (6 px por debajo, hijo del cuerpo con pivote en el cuello, `yRot = 0,35 × giro de cabeza`). Misma textura (`echidna.png` sin cambios: las dos mitades usan las filas 0-5 y 6-11 de la copia existente).
**Compilación (log del usuario, 3 errores, todos de Mabeasts):** `Villager` no existe en `net.minecraft.world.entity.npc` -> se comprueba con `EntityType.VILLAGER`; `Mob#restrictTo` no existe -> el territorio del Wagpig se aplica en `Wagpig#tick` (volver a casa si se aleja >14, soltar el objetivo a >24).
**No tocado:** ceremonia, voces, Jardín, Santuario, Return by Death, memorias, olor, resto de Mabeasts.
**Resultado de compilación:** no ejecutada aquí (sin red). Pruebas hechas: MabeastSim OK; comprobación de UV/píxeles de las dos mitades del pelo; sounds.json sin referencias rotas.

---
# v8 - Mabeasts: rediseño visual
Nuevo `tools/art/gen_mabeast_models.py`; regenerados `MabeastLayout.java` y las 3 texturas; `MabeastModel` (PartPose con rotación y offsets relativos); `MabeastSim` ampliada; docs. Sin cambios en entidades, IA, sonidos, spawn, vuelo ni Echidna.

---
# v9 - Líder Wolgarm y PACK_HUNT
Nuevos `PackLogic`, `PackHunt`, `PackSim`. `Wolgarm`: flag de líder sincronizado/guardado, `PackId`, retirada persistente, escala 1.45 por atributo, cerebro OBSERVE/FLEE/DESPERATE, melee condicionado, `die()` dispara la dispersión. `MabeastGoals`: `LeaderCommand`, `PackRetreat`, `escapePath`; `Pack` usa el líder guardado; `NoticePlayer`/`FollowScent` respetan la retirada. `MabeastEntities`: `PackHunt.init()`.

---
# Audio de las Mabeasts (cuenta 3)
- Reemplazados los 9 sonidos anteriores por 41 archivos OGG originales (18 eventos, varias variantes por evento, `attenuation_distance` propia). Sintesis propia en `tools/audio/mabeast_synth.py` + `gen_mabeast_audio.py` (ver `AUDIO_MABEASTS.md`). Sin audio vanilla, sin muestras.
- `sounds.json`: reescritas solo las entradas `mabeast.*` (las otras 62 intactas).
- Java (minimo, solo conexion): `MabeastSounds` (+9 eventos y `play()`), `Wolgarm` (ataque, gruñido con objetivo, aullido ocasional), `Wagpig` (advertencia, embestida, impacto), `BlackWingedRat` (alerta, despegue, aleteo). Con enfriamientos; nada suena en cada tick.
- `tools/art/gen_mabeasts.py` ya no regenera sonidos (sale antes) para no pisar los nuevos.
- No tocado: Echidna y sus 57 audios (huella md5 identica), modelos, renderers, animaciones, IA, spawns, Santuario, checkpoints, memorias.
- Pruebas: archivos/rutas/eventos verificados por script; `MabeastSim` OK. **Sin compilar con Gradle ni probar en Minecraft; sin escuchar los audios** (solo niveles, duraciones y espectrogramas).

---
# Audio de las Mabeasts - ampliacion (lote 2)
- +29 OGG originales en 12 eventos nuevos (total 70 archivos / 30 eventos): pasos (Wolgarm caminar/correr, roce con vegetacion, Wagpig normal/embestida), aleteo rapido de la rata, llamadas y respuestas de las ratas, respuesta de manada y aullido lejano del Wolgarm, alertas de Wolgarm y Wagpig. Los 41 del lote 1 NO se tocaron (md5 identicos).
- Java (solo conexion de sonido): `MabeastSounds` (+12 eventos, `running()`), `MabeastGoals` (+`packLeader`, y `Pack.leader()` lo reutiliza; mismo comportamiento), `Wolgarm` (`setTarget`, `tick`, `playStepSound`, ambient por estado, aullido del lider y respuestas), `Wagpig` (`setTarget`, `playStepSound`), `BlackWingedRat` (aleteo rapido y por velocidad, llamada/respuesta).
- `tools/audio/`: `mabeast_synth2.py`, `gen_mabeast_audio2.py` (tambien genera `demos/`), `verify_mabeast_audio.py`.
- `demos/`: DEMO_WOLGARM, DEMO_BLACK_WINGED_RAT, DEMO_WAGPIG (.wav + .mp3 + indice con tiempos).
- No integrado con las etapas 6.1/6.2 del Santuario (otra linea): ver `INTEGRACION_PENDIENTE.md`.

---
# Leviatán — Etapa 1 (modelo y entidad)
Nuevo paquete `leviathan/` (5 clases, una generada), `client/leviathan/` (3 clases), textura `leviathan.png` generada, herramientas `tools/art/{leviathan_model,gen_leviathan,preview_leviathan}.py`, `LeviathanSim`. Cambios en existentes: 3 líneas de `fabric.mod.json`, 1 clave de lang por idioma. Detalle completo, riesgos y APIs sin verificar: **LEVIATAN_PROGRESS.md**. Sin compilar con Gradle y sin probar en Minecraft.



## Fusion (Ballena Blanca 2 + Cuevas + Jardin cinematico + Culto)
Base: Ballena Blanca 2. Se anaden: cuevas de Wolgarm (DenCave, Eco*), cinematica de entrada al Jardin (GardenIntro*, mixins, TeaCeremony.ensurePresent), Culto de la Bruja (cult/, client/cult/, recursos). fabric.mod.json, lang y pickaxe.json unidos. Sin compilar (sin jars de Minecraft): compilar con gradle build en PC.


## 2026-12-04 — Limpieza del árbol, comandos de bioma, rendimiento
Modificados: LifausService, LeviathanPart/Entity/Entities/Service. Borrados: LifausMeadow, LifausArena, LifausSim, LifausFixSim. Nuevo: BIOMA_Y_RENDIMIENTO.md. Detalle en ese archivo.

## Efecto visual de muerte + fix de compilacion
- Integrado el efecto de Return by Death (ver EFECTO_MUERTE.md).
- Fix: LeviathanService importaba ServerEntityEvents de `api.entity.event.v1`; el paquete correcto es `net.fabricmc.fabric.api.event.lifecycle.v1`.
- Sin compilar con Gradle aqui; compilar con gradlew.bat clean build.

## Cambios (v11) - bioma Lifaus sobre Plains natural
- Sitio: anillo de ~5000 bloques de (0,0) (4800-5200), solo donde el bioma natural es Plains (centro + 8 puntos). RULES 5.
- Ya no se pinta bioma propio: queda el Plains natural. El terreno se nivela como antes y se eliminan TODOS los troncos y hojas de la zona (cuadrado + falda).
- Lag: comprobacion de zonas protegidas despues del terreno; max 1500 candidatos. Efecto de muerte eliminado.
- No se reconstruyo el Gran Arbol (se elimino antes por rendimiento).
- No compilado con Gradle aqui.
- v12: se eliminaron las condiciones del area 400x400 (agua, relieve, pendiente...). Solo se exige Plains natural en el centro, sin zona importante ni aldea. El area ya no nivela el terreno: solo elimina troncos y hojas.

## Etapa 3 - cinematica de aparicion (mejora parcial) - 2026-12-04
- LifausFog.ENCOUNTER_DENSITY 1.0 -> 0.7 (niebla del encuentro al 70%).
- LeviathanIntro: linea de tiempo 280 ticks (~14 s): ambiente/niebla 0-60, camara de descubrimiento desde 60, ballena creada en 110 (oculta por niebla, 40 bloques adelante / 28 arriba), rugidos lejano -> medio -> cercano (45/170/215), fin 280. Sonidos existentes reutilizados.
- WhaleIntroClient: la camara sigue la posicion REAL de la ballena (cache cada 5 ticks); fase 1 cerca del jugador girando al cielo, fase 2 se aleja hasta 9 bloques. Barras y vigneta sin cambios.
- Sin tocar: combate, IA, modelo, terreno, Arbol de la Bruma.

## Etapa 4 - combate fase 1 (100% -> 60%) - 2026-12-04  [SIN COMPILAR, SIN PROBAR]
- NUEVO leviathan/LeviathanCombat.java (servidor): estados IDLE/FLYING/APPROACH/TELEGRAPH/ATTACK/RECOVERY/DAMAGED/TRANSITION/DEFEATED; ataques EMBESTIDA, MORDIDA (solo zona HEAD), RAYO (anillo de particulas + rayo visual, punto fijado 15 ticks antes), PASADA AEREA (viento + empuje). Seleccion ponderada: sin repetir el ultimo, penaliza el anterior, segun distancia/altura; no ataca si el jugador esta bajo techo.
- LeviathanEntity: hooks de steering (objetivo/velocidad/giro/aceleracion), tope de dano 6% por golpe, piso del 60% en fase 1, intocable en TRANSITION, humo progresivo (<80% vida, cliente), guardado CombatOn/Phase1Done, startCombat()/stopCombat().
- Barra de vida unica (ServerBossEvent "Ballena Gigante"), solo jugadores a <180 bloques.
- Transicion al 60%: ruge, asciende, queda volando sin ataques y llama a LeviathanCombat.PHASE_1_END (punto de conexion Etapa 5; nada de Etapa 5 implementado).
- LeviathanIntro: la ballena nace invulnerable y el combate empieza al terminar la aparicion. Comando admin nuevo: /zeroleviathan combat.
- LeviathanModel: aleteo de alas y cola mucho mas lento (cola ~46 ticks/ciclo, alas ~93 ticks/ciclo; antes ~11 y ~18) y alas algo mas amplias.
- Hitboxes: ya existian por zonas (HEAD/BODY/TAIL) desde la Etapa 2; no se cambiaron.

- (2026-12-04) Barra de vida: blanca, titulo 'Ballena Blanca'. Reaccion al golpe: sacudida breve de cabeza/torso (LeviathanRenderer.State.hurt, LeviathanModel). Sin compilar.

- Heridas: leviathan_damaged.png se usa por debajo del 80% de vida (LeviathanRenderer, desde la vida sincronizada). Se quito el humo. bloody/dying reservadas para Etapa 5+. Sin compilar.

- (2026-12-04) Se descarto la barra personalizada: vuelve la barra de vida estandar de Minecraft (ServerBossEvent), blanca, titulo 'Ballena Blanca'.

- (2026-12-04) PARTE 16 barra de vida del jefe: LeviathanBarPayload + client/leviathan/LeviathanBarClient (arriba al centro, 'BALLENA GIGANTE', marco de acero oscuro con puntas, vida blanca, estela roja de dano, flash+temblor al golpe, porcentaje). Fuente unica: vida real de la entidad (servidor). Envio solo al cambiar vida + latido cada 3 s (cubre reconexion); a participantes o jugadores a <96 bloques. Clones y partes no la usan (startCombat ignora clones). Reemplaza la barra vanilla (ServerBossEvent eliminado). La barra vive con el combate: Etapa 5-8 deben mantener la misma entidad original y no llamar a stopCombat. SIN COMPILAR, SIN PROBAR.

- (2026-12-04) Barra rediseñada tipo packs de texturas (alas/cuernos de acero, emblema de ballena, colmillos, nombre partido BALLENA | GIGANTE): textures/gui/leviathan_bar_frame.png (320x44) y _fill.png (240x10). Sin compilar.

## Etapa 5 - original + dos clones (60% -> 30%) - 2026-12-04  [SIN COMPILAR, SIN PROBAR]
- NUEVO leviathan/LeviathanClones.java (servidor): al 60% (LeviathanCombat.PHASE_1_END) la original sube a una orbita alta (+55 sobre el jugador) perdida en la niebla; clon 1 a los 4 s y clon 2 a los 11 s (90 bloques, 18 arriba, ocultos por la niebla). Maximo 2 clones, lista unica, se descartan solos si no tienen dueno, al morir/descargar la original (clear) y al llegar al 30% (retire).
- Clones: misma entidad/modelo/textura (LeviathanEntity clone=true); inmortales (LeviathanHitboxes.appliedDamage = 0 para clones, ya existia), solo destello + sonido de golpe; espejan la VIDA de la original solo para mostrar las mismas heridas (nunca danan ni reducen la barra). Sin barra propia (la barra solo la envia la original), sin botin.
- LeviathanCombat generalizado: la original en etapa 5 solo usa RAYO (cada 10-16 s); los clones usan EMBESTIDA/MORDIDA/PASADA (cada 7-12 s, nunca rayo). Regla: ninguna ballena inicia un ataque si otra esta en TELEGRAPH/ATTACK.
- Pistas para hallar a la original (sin flecha ni marcador): 1) sombra grande de particulas de humo en el suelo bajo ella (28x10; los clones solo una mancha chica; no se dibuja si esta a <8 o >150 bloques de altura); 2) cada ~25-40 s el cielo se abre (niebla baja a 0.30 durante ~3 s); 3) aleteo grave (pitch 0.45, vol 7) y rugido lejano en su posicion REAL (los clones suenan mas agudos y bajos); 4) antes del rayo, destellos de energia/nubes alrededor de ella y apertura del cielo.
- Niebla etapa 5: LeviathanClones.STAGE5_FOG = 0.80 (sube gradual desde 0.70, usa el mismo LifausService.setEventFog; sin segundo sistema).
- Entidad: campo stage (4/5/6) guardado en NBT (compatible con Phase1Done); piso de vida 60% en etapa 4 y 30% en etapa 5-6; al 30% transicion (rugido, asciende), stage=6, clones se retiran y se llama a LeviathanCombat.PHASE_2_END (punto de conexion etapa 6). Si el servidor reinicia en etapa 5, la original reanuda y vuelve a generar los clones.
- Comando de prueba: /zeroleviathan stage5.
- NO hecho: cinematica del ojo, plataforma del lomo, etapas 6+.

- Fix compilacion: LeviathanCombat.hideBar usa ServerLevel#getServer (Entity#getServer no existe en 1.21.11).

- (2026-12-04) Fix ataques: embestida/mordida/pasada no llegaban al jugador porque el piso de altura (8 bloques sobre el suelo) mantenia el cuerpo por encima; ahora el ataque baja a clearance=3 y el objetivo de la embestida pasa a lock.y+3; la deteccion de impacto se ensancha (inflate 1.0/2.5/1.0). El rayo no cambia.

## Correccion cinematica etapas 3 y 5 + avisos de ataque - 2026-12-04  [SIN COMPILAR hasta que lo hagas vos]
- Representacion cinematica temporal: LeviathanEntity.startCine (mismo modelo/animaciones, vuelo guionado en linea recta, sin IA, partes, dano ni colision, no se guarda: si queda tras recarga se borra). La real se crea SOLO al final con la misma pose y velocidad (setFlightSpeed) y el original/clon real toma el control sin corte.
- Etapa 3 (LeviathanIntro): niebla 0.7 -> se abre (t110-140) mientras la representacion cruza ~30 bloques sobre el jugador (empieza a ~54 bloques dentro de la niebla en t100, a 0.6 bl/tick) -> se cierra; swap a la ballena real en t250; combate recien en t280. La entidad real ya no se genera antes. Camara de la cinematica sigue a la entidad (rev. cabeza->cola al pasar).
- Etapa 5 (LeviathanClones): rugidos desde distintas posiciones, sombras grandes (humo) de cada representacion, clon 1 (t80) y clon 2 (t200) entran como representaciones (90 bloques, +22 de altura, pasan por el costado) con la niebla abriendose; swap a clon real a ~32 bloques; camara modo 1 (t210, 110 ticks, movimiento congelado) muestra clon bajo -> otro -> original arriba; ataques habilitados en t340. Limpieza: clear()/retire() descartan clones, representaciones y descongelan jugadores.
- IntroCamPayload gano campo mode (0 = una ballena, 1 = varias).
- Ataques visibles: con niebla de 10-15 bloques la ballena preparaba el ataque a 45-75 bloques sin que se viera nada. Ahora la embestida/pasada marcan un carril de particulas en el suelo, la mordida un anillo, y suenan rugido y aleteo desde el lado de donde viene; distancias de aproximacion reducidas (50/45/45/55).
- NO hecho / limitaciones: sin compilar ni probar en el juego; nubes = niebla (no hay nubes reales por entidad); la revelacion cabeza->cola depende de la apertura de niebla y la trayectoria, no de una mascara; el swap puede mostrar un salto minimo de animacion de aleteo.

## ETAPA 6 - asalto al lomo (QTE, plataforma, equilibrio) - 2026-12-04  [SIN COMPILAR, SIN PROBAR]
- Niebla: fija SIEMPRE en LifausFog.ENCOUNTER_DENSITY (70%) en etapas 3 y 5 (sin aperturas ni aumento); las pasadas cinematicas vuelan mas bajo (~14 bloques del jugador/clones) para que se vean dentro de la niebla.
- Etapa 6 = stage 6 de la entidad (tras el 30%): original unica, mas agresiva (pausa 60-110 ticks), ataques de etapa 4 + nuevo ataque LOW (vuelo bajo lento a altura del cuerpo). Piso de vida provisional 15% (PHASE_3_FLOOR) hasta que la etapa 7 defina su umbral (no hay transicion).
- NUEVO leviathan/LeviathanPlatform.java: plataforma en el marco de la ballena (TOP = mediana del dorso de las slices BODY, ZMIN..ZMAX = 76% central del torso, HX <= 6); toLocal/fromLocal usan LeviathanHitboxes.pose (misma transformacion del renderer: yaw, pitch y bank).
- NUEVO leviathan/LeviathanRide.java (servidor): estados por jugador GRAB_QTE -> CLIMBING -> ON_BACK <-> BALANCE_QTE -> LOSING_BALANCE -> FALLING -> RECOVERING; oportunidad A (EMBESTIDA a altura del cuerpo) y B (LOW); ventana de agarre 30 ticks y de equilibrio 40 (configurables: GRAB_WINDOW, BALANCE_WINDOW, COOLDOWN); un solo QTE por jugador, ids por QTE; caida sin muerte (SLOW_FALLING hasta aterrizar); limpieza por muerte/Return by Death/desconexion/dimension/fin de combate (clearAll).
- Maniobras de la ballena con jinetes (LeviathanRide.driving): giro izq/der, descenso, ascenso y sacudida; aviso 30 ticks (sonido + texto), activa 50; QTE por maniobra con teclas normales de Minecraft: izquierda, derecha, agacharse, saltar, correr x4 (sin KeyMapping nuevo).
- NUEVO client/leviathan/LeviathanRideClient.java: carry del jugador con el lomo (coordenadas locales respecto de la pose anterior reaplicadas a la actual; suelo virtual dentro de la huella: camina, corre y salta; fuera de la huella cae), animacion de subida de 14 ticks, HUD del QTE. RidePackets: State, Qte (S2C) y Press (C2S).
- Comando de prueba: /zeroleviathan stage6.
- Los jinetes son inmunes a los ataques de la propia ballena mientras estan encima. Barra de vida sin cambios (una sola).
- PENDIENTE / LIMITACIONES: sin compilar ni probar; la plataforma es virtual (cliente la sostiene, servidor valida; no hay colision real de motor); resetFlyingTicks() sin verificar; sin camara de vaiven/vibracion ni sonido de viento propio; cinematica de perdida del ojo NO implementada (la transicion al 30% sigue sin ella); sin pruebas de Return by Death ni multijugador; umbral de etapa 7 sin definir (piso 15% provisional).

## 2026-12-07 — Auditoría (sin compilar ni probar en juego)
- MapCleanup: lista blanca de 27 bloques medidos de la estatua (antes: todo no-aire salvo árbol).
- MapTreeFall: chunks forzados durante la caída y liberados al terminar/arrancar sin caída pendiente.
- TombDoor: limpieza de estado al desconectarse.
- build.gradle: `libs/*.jar` opcionales (no están en el ZIP, nada los importa).
- Nuevo tools/verificar_proyecto.py. Informes: INFORME_AUDITORIA.md, PRUEBAS_EJECUTADAS.md, PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md.

## 2026-12-07 (continuación) — Ballena Blanca fases 3-5 + árbol  [SIN COMPILAR, SIN PROBAR EN JUEGO]
- NUEVO leviathan/FinaleState.java (estado puro y persistente), FinaleGeometry.java (cámara interior), WhaleFinale.java (lógica de servidor: ojo, herida, interior, cuña, QTE, caída, muerte); registrado en fabric.mod.json.
- LeviathanCombat: PHASE_3_FLOOR 0.15→0.20; hook PHASE_3_END; stage 6→7 al 20%; `untouchable` desde stage 7; disparo de transición si se carga exactamente en un piso de vida (bug de bloqueo); `WhaleFinale.holds/steer` gobierna a la ballena durante los pasos del final.
- LeviathanEntity: `finaleKill`, `hurtPart` avisa a WhaleFinale (ojo), inmunidad en stage>=7.
- LeviathanService: PHASE_2_END→beginEye, PHASE_3_END→beginInside. LeviathanRenderer: texturas bloody (<=30%) y dying (<=8%).
- MapTree: STUMP_TOP_Y y `removeInFall`; MapTreeFall: no quita madera del tocón, `remainingFraction`, libera chunks forzados en SERVER_STOPPING.
- MapCleanup.STATUE pasa a public (el interior lo usa para no chocar con restos de la estatua).
- Tests: tools/.../FinaleSim.java. Docs: INFORME_BALLENA.md, CLASES_PRECOMPILADAS.md.
- NO se tocó: modelo, hitbox, ataques de fases 1-2, clones, aparición, niebla, Return by Death, .class precompiladas.

## 2026-12-08 — Corrección final: propiedad de bloques + persistencia segura  [SIN COMPILAR, SIN PROBAR EN JUEGO]
- NUEVO map/TreeManifest.java; NUEVO resources/data/mzcheckpoint/great_tree.bin; NUEVOS tools/generar_manifiesto_arbol.py y tools/mca_lector.py.
- map/MapTreeFall.java: la capa usa `TreeManifest.clearLayer` (solo bloques del manifiesto); no arranca sin manifiesto; `available()`.
- map/MapTree.java: eliminado `removeInFall` (material+caja ya no prueban propiedad); queda `STUMP_TOP_Y`.
- NUEVO leviathan/FinaleStore.java (guardado con .bak + CRC, carga estricta, modo seguro); leviathan/FinaleState.java: `restore`, `markDirty`, `valveHitsOf`.
- leviathan/WhaleFinale.java: usa FinaleStore, `locked()`, comando `/zeroleviathan finale recuperar <PASO>`, Cuña idempotente en EXIT, final sin manifiesto.
- Tests: FinaleSim 178 (incluye TreeOwnershipSim y StoreSim). Prueba de mutación: con la regla rota (sin manifiesto) la prueba falla (243 ajenos perdidos).

## 2026-12-08 — Cinemáticas completas de la Ballena Blanca  [SIN COMPILAR, SIN PROBAR EN JUEGO]
- NUEVO leviathan/{SceneScript,SceneBuilder,SceneCamPayload,WhaleScenes,WhaleSounds}.java; NUEVO client/cinematic/SceneClient.java; fabric.mod.json (+WhaleScenes, +SceneClient).
- mixin/CameraCinematicMixin (cámara de escenas + modelo real visible), mixin/GameRendererMemoryMixin (HUD de escenas).
- LeviathanEntity: `REVEAL` sincronizado; LeviathanRenderer.State.reveal; LeviathanModel.assemble (ensamblado por partes).
- LeviathanIntro: escena 1 (3ª persona, sombra, ensamblado, título, sonidos propios; 345 ticks). LeviathanClones: retirada con cámara, silencio, desarme de clones (40 ticks), pistas de combate, sonidos propios; `shadow` pasa a package-private.
- WhaleFinale: escenas 3–11; EYE_OPEN=300, EYE_TIMEOUT=900, HIT_LEN=250, EXIT_LEN=120, FALL_MIN=420; QTE: primer aviso tras la escena de la Cuña, retroceso antes de la caída; se elimina `cam()`.
- Barra de jefe: "BALLENA / BLANCA". 18 sonidos .ogg originales (assets/.../sounds/whale), sounds.json, tools/generar_sonidos_ballena.py.
- Tests: tools/.../SceneSim.java (455 211 comprobaciones); verificar_proyecto.py ampliado (561).
- NO se tocó: modelo (geometría), hitbox, ataques fases 1-2, clones (lógica), niebla, Return by Death, .class precompiladas, Santuario.

## Sección 17 - Restauración ambiental (revisión)
- Ya implementado y verificado por lectura: WhaleAftermath (una sola vez, idempotente), LeviathanIntro.restoreWeather (clima previo persistido en storm.prev), LifausService.encounterOver (niebla 0, sin participantes), onJoin, re-aplicación al arrancar con paso DONE.
- Corregido: Rewind.restoreTimeAndWeather ya no restaura lluvia de un snapshot tomado durante la tormenta si la Ballena fue derrotada (archivo: Rewind.java).
- NO compilado ni probado en Minecraft (sin red para Gradle en este entorno).

## Entrega continuación (2026-12-08) — SIN compilar ni probar en Minecraft
- **Combate fase 2:** revisado por lectura; ya cumple el reparto (original = solo rayo en órbita alta; clones = ataques físicos y pases bajos para montar). Sin cambios.
- **Corte del estómago (9.2):** `SceneBuilder.coreDown` rehecha (120 ticks): vista desde el hombro, primer plano del tajo, apertura con convulsión, fundido; `WhaleFinale.tickExit` sincroniza partículas de tajo (ticks 22-45), apertura del núcleo + sonido + rugido (tick 45). Cámara solo dentro de la cámara interior. SceneSim: 0 fallos.
- **Cadáver permanente (11.1):** `LeviathanEntity.makeCorpse` (stage 9): misma entidad/modelo, textura "dying" (vida 5%), sin IA, sin hitboxes, invulnerable, persistente por NBT; `WhaleFinale.finish` lo deja bajo el árbol en vez de matarlo; `/zerowhale reset` lo elimina.
- **Árbol caído (11.1):** `map/FallenTree` (modelo procedural pequeño, ~5-10 mil bloques: tronco de 97 bloques al costado del tocón + copa), se coloca al terminar el derrumbe (`MapTreeFall`), solo en celdas de aire/reemplazables, con registro `fallen_tree.bin`; `MapTreeFall.restore` lo quita exactamente. No rota los ~200.000 bloques.
- **Santuario:** `map/SanctuaryRoom` (una vez por mundo, con respaldo `backup_migracion4_sala.txt`): retira el bloque de comandos, tripwire y ganchos (los únicos mecanismos viejos medidos en el mapa real) y reestiliza TODA la sala (suelo, paredes, techo) a deepslate oscuro con pilares y faroles de almas; no toca el cuadrado del colgante ni las puertas. `map/SanctuaryDoor`: la puerta este se cierra al entrar con el collar (si aún no volvió del Jardín), no sella a nadie dentro, se libera a los 90 s y se abre al quedar vacía.
- **2.2 sala delantera:** ya estaba implementado (`TombDoor.grant` al salir del Jardín, persistente por jugador, no depende de morir/reiniciar). Sin cambios.
- **Pendiente real:** compilar (`gradlew clean build`), probar en juego todo lo anterior, cinemática de entrada a la boca/expulsión sin revisar a fondo, evaluación formal de cinemáticas híbridas (ver abajo).
- **Cinemáticas híbridas (13), recomendación:** tiempo real con cámara controlada + fundido a negro para entrada a la boca, interior y escape (la geometría cambia entre escenarios: el negro oculta el corte); tiempo real para el corte del estómago y la caída del árbol (necesitan ver bloques/entidades vivas); no usar video externo (no está incluido en el mod y no sincroniza con multijugador).

## Entrega 3 — combate (causa raíz medida), puertas, cámara — SIN compilar ni probar en Minecraft
**Causa raíz de que la Ballena (fases 1, 2 y 3) no golpee** (hallada con `tools/.../CombatDyn.java`, dinámica de vuelo real con `LeviathanFlight` y las rebanadas de hitbox reales):
- La embestida apuntaba a `lock + dir*90` a y+3: la pendiente hacia un punto a 130 bloques es ~5° (la traza se quedaba en pitch 5.2°) → cruzaba al jugador a ~13 bloques de altura. Además el pitch máximo era 18°. **Medido: 0 % de impactos.**
- La mordida avanzaba a 0.6 b/tick durante 45 ticks (27 bloques) para una aproximación de 45: nunca llegaba. Además la cabeza está 11-28 bloques delante de la posición de la entidad.
- Corrección común (`LeviathanCombat.strikeAim/strikeAhead`, `LeviathanEntity.steer`): picada que apunta a la posición bloqueada del jugador (pies justo bajo los suyos) y luego sigue de largo; pitch hasta 35° en ataques; telegraph gira 3°/tick para encarar; mordida a 0.9 b/tick, 75 ticks, cabeza sobre el jugador; ATTACK en modo fantasma (no choca con el terreno); detección de daño con barrido de la hitbox real (`LeviathanEntity.sweptHit`, mismas matemáticas que el render, sin depender de las entidades-zona que se actualizan cada 2 ticks); aletas anchas (±21) no dañan: el carril de esquiva es el cuerpo (±9, partículas ajustadas). Fase 3: embestida 1.3, mordida 1.1, telegraph 30 % más corto, recuperación 45 ticks. Clon B ahora también embiste (peso 2).
- **Resultado simulado (400 intentos/caso, suelo plano, jugador quieto):** embestida 0 % → 90 %; mordida 0 % → 88 %; con esquiva de 12 bloques: 1 % y 6 %.
- La original en fase 2 sigue solo con rayo (sin cambios).
**Puertas:** `SanctuaryDoor` ya no depende de haber salido del Jardín (la prueba anterior probablemente fallaba porque el jugador ya estaba "granted"): se arma al ENTRAR por la puerta este con el collar. `TombDoor.realDoor`: la puerta del frente ahora es de BLOQUES REALES, cerrada por defecto, se abre solo cerca de un jugador desbloqueado.
**Cámara:** `SceneClient`: la colisión ya no trata las 150k hojas del árbol como paredes (colapsaba toda toma del árbol a 0.35 bloques dentro del follaje = "solo cielo").
**NO hecho en esta entrega:** rehacer las cinemáticas A-G de cero, árbol caído fiel al original (réplica del manifiesto), cadáver de bloques. El cadáver sigue siendo la entidad estática de la entrega 2. Fase 1 "niebla localizada": no existe como ataque separado (solo el FLYBY).

## Entrega 4 — árbol caído fiel + cadáver de bloques — SIN compilar ni probar en Minecraft
- **Árbol caído = el árbol real:** `map/FinaleReplica` rota el manifiesto del Árbol de la Bruma (mismas 44.848 maderas / 152.738 hojas: tronco, raíces, ramas, copa y proporciones) 90° y lo tiende a lo largo de +X, 22 bloques al costado del tocón. El lado de la copa que cae al suelo se aplasta; el superior conserva el 60 % de su altura. Madera = oak_wood y hojas persistentes, igual que la restauración. Se construye en rebanadas (3 capas por tick, sin pico de lag), solo sobre aire, con registro `finale_replica.bin` (se guarda cada 20 ticks y se reanuda tras reiniciar). `FallenTree` (tronco vanilla) eliminado.
- **Cadáver de bloques:** voxelizado desde los cubos reales del modelo (cabeza, mandíbula, dientes, cuerno, torso, aletas, cola; 2.821 bloques, 62 de largo, ±22 de ancho, aplastada al 60 % de altura), blanco/gris con manchas de sangre, debajo del tronco. El modelo/entidad de combate NO se modifica (vuelve a morir con `finaleKill`; `makeCorpse` queda sin uso).
- **Reset:** `MapTreeFall.restore` llama `FinaleReplica.remove`: borra solo las posiciones registradas que sigan siendo bloques de la paleta.
- **Cámara caída del árbol:** la toma 10 ahora encuadra la réplica del árbol caído.
- Prueba: `tools/.../ReplicaSim` (conteos y extensión) 0 fallos; SceneSim 0 fallos.
- **Sigue SIN rehacerse:** cinemáticas A (aparición), B (clones), C (ojo), D (se come al jugador) y F (expulsión): solo se mejoró la colisión de cámara (hojas) y la toma del corte del estómago (E). Hace falta probarlas en el juego para decidir qué rehacer.

## Prototipo de generación natural (templo de Petelgeuse) — 2026-12-09
- Preset `mzcheckpoint:rezero_proto` (superficie plana, suelo y=63). Solo afecta a mundos creados con él.
- `worldgen/`: layout por semilla guardado en `mzcheckpoint/rezero_layout.properties` y colocación del templo por recortes de chunk (sin mixins).
- `LifausService`: en ese preset no se nivela terreno; el bioma y lo demás siguen igual.
- Sin probar en Minecraft. No incluye adaptación del terreno (el preset es plano).

## Corrección del prototipo natural — 2026-12-09
- El preset ya no es plano: Overworld vanilla (ruido + multi_noise) con la fuente `mzcheckpoint:overworld`, que solo marca el mundo.
- El templo se añade con `BiomeModifications` en el último paso; en el generador plano el paso usado antes se descartaba.
- La altura se calcula con el generador (sin cargar chunks) y se guarda junto a x/z. No hay adaptación del terreno.
- `tools/smoke/` arranca un servidor real (workflow `smoke`, commits con `[smoke-eula]`).
- Los mundos creados con el preset plano anterior quedan obsoletos: crear uno nuevo.

## Templo enterrado y cortes de la plantilla — 2026-12-09
- `TempleTerrain`: durante la generación despeja el terreno natural sobre el nivel del templo, rellena huecos y crea laderas de 48 bloques desde los bordes (`proto/petelgeuse_edge.txt`).
- Solo afecta chunks nuevos. Puede recortar estructuras vanilla que caigan en esa zona.

- Montaña del templo rellena de piedra bajo la cáscara exportada (`proto/petelgeuse_floor.txt`). Una cueva natural que hubiera ahí no está en los datos.

## Regiones RezeroMap: capa de datos — 2026-12-09
- `tools/regiones/gen_regions.py` genera `data/mzcheckpoint/regions/regions.json`: 6 grupos (`royal_capital`, `augria`, `mathers_group`, `sanctuary`, `great_tree`, `snow_forest` en el techo del Nether) con posiciones relativas al ancla de cada grupo, sin coordenadas absolutas ni rotaciones. Excluidas: `augria_room_meadow`, `augria_room_tunnel` (reservadas), 26 piezas.
- `tools/regiones/check_regions.py` (paso nuevo de CI): existencia y tamaño NBT de las 1.276 piezas frente al manifiesto, sin duplicados ni solapes entre piezas ni entre construcciones (los caminos de Augria pasan por las demás a propósito). Resultado local: sin errores.
- Huellas: royal_capital 1206x1151, augria 2056x1400, mathers_group 643x778, sanctuary 409x271, great_tree 181x239, snow_forest 860x873.
- NO hecho todavía: generalizar el Java, planificador de regiones, Nether Roof, comandos `/rezero`. El preset del templo no se tocó. Backup: rama `backup/pre-regiones-b7feacc`.

## Planificador de regiones (puro) y tabla de biomas — 2026-12-09
- `worldgen/RegionData` (lee `regions/regions.tsv`), `RegionRules` (biomas permitidos por construcción), `RegionPlanner` (anillo 1.500–10.000 desde 0,0 con toda la huella dentro, separación >=256 entre huellas de la misma dimensión, preferencia por >=1.500 de hueco, bioma y relieve comprobados en rejilla de 64 bloques, determinista por semilla). Si no hay sitio válido la región queda **sin colocar**; nunca se fuerza un bioma incorrecto.
- Prueba `tools/com/mzcheckpoint/worldgen/RegionPlannerSim.java` (en `run_pure_tests`): 12 semillas en un mundo falso, determinismo, anillo, separación, honestidad de bioma, mundo solo-océano => nada colocado, y corte por chunk de las 1.276 piezas (cobertura exacta). Es un mundo falso: NO demuestra que el mundo real tenga sitios válidos.
- Tabla de biomas. Confirmado (canon): la Torre de Pléyades está en las Dunas de Augria (otakumode.com/otapedia/anime/re_zero/rezero_pleiades). Dato del mapa original: `bioma_terreno_esperado` del manifiesto. Decisión de diseño: el resto (ver `RegionRules.java`). Incertidumbres: la capital real de Lugunica en el mapa estaba sobre sabana/desierto y aquí se usan llanuras (pedido del usuario); Port Bloodsand sin océano (pedido de evitarlos), si debe ser costero no está decidido; Gran Árbol: el mapa decía jungla, el pedido decía praderas de Lifaus (se aceptan junglas/bosques/taiga alrededor).

## Preset "RezeroMap (regiones)", generación natural, Nether Roof y comandos — 2026-12-09 (SIN COMPILAR NI PROBAR: ver estado)
- Preset nuevo `mzcheckpoint:rezero_map` (fuente de biomas `mzcheckpoint:overworld_regions`), independiente del preset del templo (`rezero_proto`, intacto). Solo ese preset activa la feature; mundos normales no cambian (la feature sale si la fuente de biomas no es la suya).
- `RegionLayout`: al crear el mundo planifica las 6 regiones con el terreno real (biomas y alturas del generador, sin cargar chunks) y las guarda en `mzcheckpoint/rezero_regions.properties` (no cambian al reiniciar). Región sin sitio válido: queda `unplaced`, se avisa en el log y no se genera.
- `RegionFeature` (una feature para Overworld y Nether): cada chunk escribe solo su porción de cada construcción (plantillas recortadas a la caja del chunk), sin rotaciones y con posiciones relativas del grupo. `RegionTerrain` ajusta al terreno sin aplanar: rellena huecos pequeños bajo la cáscara exportada (<=14) y une con rampas de <=32 bloques; no toca columnas sin bloques exportados; los caminos de Augria no remodelan terreno. Datos: `regions/terrain/*.bin` (rejilla 4x4 de altura máx/mín, `tools/regiones/gen_terrain.py`) y "suelo" por construcción (`bottom_moda+3`; con el templo da 7, igual que el dato medido antes).
- Nether Roof: `snow_forest` se coloca con origen en y=128 sobre el techo de bedrock (como en el mapa original, sin remodelar nada del Nether inferior), con su propia posición en el anillo 1.500–10.000 (no depende del terreno).
- Comandos `/rezero tp <lugunica|augria|mathers|sanctuary|great_tree|snow_forest>`, `/rezero tp help`, `/rezero list`, `/rezero info <región>`: solo admins (o un jugador en mundo individual). `tp` genera sincrónicamente los chunks de la llegada (24 bloques al oeste de la construcción de referencia y el borde de esta), busca suelo seguro y teletransporta a la dimensión correcta. Reservadas (Pléyades) no aparecen. "generada" = ya se escribió algún trozo (se guarda en el layout).
- Pruebas: `RegionPlannerSim` (puro, ejecutado y OK) y `tools/smoke/smoke_regions.py` (job `regions` en smoke.yml, commits con [smoke-eula]): mundo normal intacto, anillo y separación, comandos, generación fuera de orden con reinicio, persistencia, bloques frente a plantillas y entidades sin duplicar.
- NO hecho / limitaciones: ambientación de bioma propia del techo del Nether (el bioma sigue siendo el del Nether); protección frente a estructuras vanilla o construcciones de jugadores solo por ser chunks nuevos (las estructuras vanilla pueden quedar recortadas, no se probó); multijugador y visual en el juego sin probar; si el mundo real no tiene un sitio válido para una región (p. ej. Augria exige desierto y bosque a la vez), queda sin colocar.

## Integración de los sistemas del mapa en RezeroMap (regiones) — 2026-12-10 (compilación y pruebas de juego pendientes)
- **Una traslación rígida por región** (`map/MapFrame`): cada región generada es la estructura original movida por (origen en el mundo − origen en el mapa; Santuario `-508,57,-1246`, Árbol `80,66,-1388`). `MapSanctuary`, `SanctuaryRoom`, `MapTree` y `MapZones` ahora guardan coordenadas de MUNDO (mutables, `shift`); en mundos plantilla el desplazamiento es 0 y no cambia nada. Se aplica al iniciar (y desde la feature de worldgen), con la ubicación persistente de `rezero_regions.properties`. `RezeroMap.active()` es verdadero también en el preset `rezero_map` (pausa los constructores antiguos y activa los sistemas del mapa); las migraciones del mapa siguen solo en mundos plantilla.
- **Portal / puertas** (sin sistema paralelo, se reutilizan `GardenGateService`, `SanctuaryDoor`, `TombDoor`): la sala del medio es la sala de 16x16 del Santuario (puerta este = entrada, oeste = sala final). `map/SanctuaryGen` escribe al generar la sala (reestilo oscuro, pilastras y el cuadrado del colgante) igual que las migraciones 2 y 4. La puerta de entrada se cierra al ACTIVAR el lugar iluminado (`GardenGateService.activating()`), no al entrar. La puerta de la sala final sigue cerrada por jugador hasta volver del Jardín. NUEVO: al salir del Santuario (>96 bloques de la sala u otra dimensión) `TombDoor` revoca el permiso (persistido) y mientras el permiso está vigente el lugar iluminado no se reactiva. Las puertas ya no cargan ni generan chunks.
- **Barrera**: `BarrierService` ya usaba `MapZones`; ahora el círculo (centro, radio 224, 64 pilares) se traslada con el Santuario. Sin sitio para la región: barrera desactivada con aviso.
- **Árbol / Ballena**: `MapTree`, `TreeManifest` (cabecera con coordenadas del mapa), `LifausService` y `WhaleFinale.geo` usan el árbol generado. NO hay disparo nuevo: el encuentro sigue iniciándose con `/zeroleviathan intro` (en el historial nunca existió un disparo desde el árbol; "disparo automático" figuraba como pendiente en LEVIATAN_PROGRESS.md). Decisión del usuario: solo reconocer el árbol.
- Prueba pura nueva `MapShiftSim` (desplazamiento de sala/portal/puerta/árbol/manifiesto/zonas) y `MapSim`: OK (2,7 s). NO comprobado: compilación (maven bloqueado aquí; la hace el CI), juego, multijugador.

## Ballena: etapa 1 del rework — director modular (2026-12-10)
Nuevo: `leviathan/EncounterDirector`, `AttackLogic`, `Attacks`, `Steer`, `leviathan/fight/{AttackStage,Role,AttackDef,AttackPlanner,EncounterState,EncounterStore}`, `tools/com/mzcheckpoint/leviathan/fight/FightSim`. Eliminado: `LeviathanCombat` (sustituido 1:1). Modificados (solo referencias): `LeviathanEntity`, `LeviathanClones`, `LeviathanRide`, `WhaleFinale`, `LeviathanService`. Cambio de comportamiento: tras cada ataque hay una ventana de respuesta con daño ×1,25. Probado: `FightSim` 31 OK, `LeviathanSim` 2695 OK, `LeviathanHitboxSim` 37 OK. **No compilado ni probado en juego.** Ver LEVIATAN_PROGRESS.md.

## Busqueda de sitio robusta + limpieza de terreno por soporte — 2026-12-10 (compila en CI; sin probar en el juego)
**Busqueda de sitio (`RegionPlanner`, `RegionLayout`, `/rezero retry`)**
- Etapa 0 = la busqueda original (mismos candidatos, mismas reglas: los sitios ya persistidos y Augria NO cambian). Si falla, etapas 1-3 amplian el anillo (hasta 15.000, 25.000 y 40.000 bloques) con 12.000/20.000/30.000 candidatos nuevos (la mitad en la corona nueva; un origen nunca se evalua dos veces; presupuesto 90 s por grupo). Las reglas de bioma, agua/relieve, costa, anillo minimo 1.500, separacion 256 y zonas protegidas no se relajan.
- Sin sitio tras todas las etapas: la region queda "sin sitio" con el motivo guardado en `rezero_regions.properties` (`<region>.reason`, `.retries`) y visible en `/rezero list|info|tp`: candidatos evaluados, descartes por anillo / separacion / reglas, y las condiciones que mas descartaron (`construccion:bioma|costa|relieve|bajo_el_agua`).
- Nuevo `/rezero retry <region>` (admin): ronda r = anillo hasta min(120.000, 40.000 + 20.000 r), 60.000 candidatos nuevos, 180 s maximo. Serializado con `ensure` y con otros reintentos (`synchronized`): dos peticiones nunca ubican la misma region dos veces; una region ya ubicada no se mueve. La ubicacion elegida se guarda al instante.
- `biomeOk` sale antes cuando ya no puede aprobar (mismo resultado, menos sondeos).
**Limpieza (`RegionCleanup`, llamada desde `RegionFeature` tras `shape`/`trimVegetation`, antes de las plantillas)**
- Solo en la huella de cada construccion (sus columnas + rampa de 48 bloques, mascara por chunk cacheada) dilatada 1 bloque; en la zona 3x3 del chunk, nunca en chunks ya completos (`FULL`). Nunca se toca un bloque a o por debajo del bloque mas alto que escribe una construccion en esa columna (plantillas), ni bloques fuera de las clases listadas (cofres, mecanismos, cristales, construcciones del jugador, hojas persistentes).
- Clases limpiadas: pasto, helechos, arbustos secos, flores y plantas altas, brotes, enredaderas (vid, cave/weeping/twisting), liquen luminoso, raices colgantes, alfombras de musgo, capas de nieve, nenufares, bayas, dripleaf, estalactitas/estalagmitas, cactus, cana, bambu, hongos, azaleas; plantas acuaticas y corales sueltos en el aire (o sobre el nivel del mar); arboles cuyo tronco se corto (grupo de troncos que ya no toca el suelo, max. 500) y hojas que vanilla haria decaer (sin tronco a 6 pasos). El criterio es `canSurvive` de cada bloque y el soporte, no `isAir`/`isSolid`. Se repite de abajo arriba y de arriba abajo para plantas apiladas y cadenas colgantes.
- `RegionTerrain`: las plantas acuaticas ahora cuentan como naturales (antes quedaban); sobre el mar se reemplazan por agua en vez de aire.
- Pruebas: `RegionPlannerSim` (etapas, razon, reintento, separacion, determinismo; 10 s). NO probado: la limpieza en el juego (depende de APIs de Minecraft; solo compila en CI), tiempos de generacion, multijugador.

## RegionBlending — transiciones organicas (2026-12-10; compila en CI si el build pasa; SIN probar en el juego)
Propuesta y limites en `PROPUESTA_REGIONBLENDING.md`. Backup: rama `backup/pre-regionblending-a11044f`.
- **Arboles cortados**: foto de las hojas naturales de la banda (huella + 8) antes de `RegionTerrain.shape`; despues de `RegionCleanup` se devuelven las hojas cortadas que estan a <= 6 pasos de un tronco natural superviviente (misma regla que `RegionCleanup`, no se contradicen). Misma especie y forma (se restauran los estados originales). Solo fuera de columnas de construccion, o sobre ellas con >= 4 bloques de holgura sobre su bloque mas alto (voladizo, nunca atraviesa un edificio). No se crean troncos ni arboles nuevos.
- **Mezcla de suelos**: clases arena / arena roja / cesped-tierra / grava; cada columna de la banda (huella + `ZONA`, 16-32, por defecto 24) se mezcla con la clase vecina dominante (radio 6) con probabilidad ~ proporcion x fuerza (decae con la distancia) x ruido de baja frecuencia; franja intermedia con tierra gruesa; vegetacion compatible (hierba/flores, arbusto seco, helecho); las plantas que ya no sobreviven se quitan. Nunca mezcla con piedra ni con bloques desconocidos; solo cambia 3 bloques de superficie.
- **Bordes de estructura** (a 2-14 bloques de una columna de construccion): rocas sueltas (arenisca / arenisca roja / roca; musgosa sobre cesped), tierra gruesa o podzol alrededor de troncos (aproximacion de raices, NO hay raices de tronco), monticulos de 1 bloque solo en "labios" (vecinos a igual altura o mas). Topes por chunk: 6 rocas, 20 monticulos, 30.000 hojas.
- **Determinismo y etapas**: todo es funcion de (semilla, x, z) y de los bloques ya presentes; sin relojes; trabajo acotado por chunk (un paso por chunk del propio worldgen).
- **Seguridad**: no se escribe en columnas de construccion (salvo hojas voladas), ni en chunks completos (`FULL`), ni fuera de las clases de bloque conocidas; las regiones generadas antes de esta version no se tocan (bandera `<region>.blend` en `rezero_regions.properties`, se fija al escribir el primer chunk). Interruptores: `-Dmzcheckpoint.blend=false`, `-Dmzcheckpoint.blendZone=16..32`.
- Pruebas puras `BlendMathSim` (determinismo, transicion gradual sin escalones, ancho de franja >= 8, sin autocorrelacion en lags 4/8/16/21/32, distancia, alcance de hojas, mont.). NO probado: nada de lo visual en Minecraft ni los tiempos de generacion; se necesita un mundo NUEVO (las regiones ya generadas se saltan por diseno). Limitaciones: los troncos cortados por una obra no se reconstruyen; el resultado depende del orden de generacion de chunks vecinos (como el resto del worldgen).

## Ballena: Rayo del Cuerno (etapa 2a, 2026-12-10)
Nuevo: ataque `horn_beam` (reemplaza `sky_beam`), `fight/BeamGeom`, `LeviathanGlowLayer`, dibujo del rayo en `LeviathanRenderer`, datos sincronizados CHARGE/BEAM_LEN/BEAM_PWR/AIM_YAW/AIM_PITCH en `LeviathanEntity`, `LeviathanHitboxes.hornTip/hornTipWorld`, sonidos `whale.horn_*` (+3 entradas en sounds.json y en `WhaleSounds`), texturas `leviathan_glow*.png`, generadores `tools/generar_glow_ballena.py` y `tools/generar_sonidos_rayo.py`. (La sonda temporal de APIs se usó y se eliminó.) Probado: `FightSim` 48 OK. Sin probar en juego.

## Ballena: etapa 2b (Aullido, Zambullida, latidos de aparición)
Nuevos ataques `howl` y `plunge` en `Attacks.java` (registrados en `DEFS`/`ENTRIES`), `fight/ShockGeom.java`, latidos en `LeviathanIntro`. Probado: pruebas puras (`FightSim` 54 OK); compilación pendiente de CI. Sin comprobar en el juego.
## Rework M3 parte 1 (2026-12-11)
Maldicion del Wolgarm canonica (`CurseBook`, `CurseService`, `/zerocurse`), reemplaza el efecto Hambre; `Rewind` publico con listener y `RewindAware` (Wolgarm, Wagpig); Wagpig guarda su hogar; cristales: `PackHunt.trySpawn` y `EcosystemService.place()`/eventos respetan perimetros. Tests: `CurseSim` 26 OK. Ver `MABEASTS_M3.md`. Sin compilar con Gradle ni probar en juego.

## Rework M2 (2026-12-11)
`ScentConfig.ambientManifestations` (false por defecto) gobierna el director de susurros/pulsos/figura/mensajes en `WitchService`; no se borra codigo. `ScentSim` 48 OK. Ver `MANIFESTACIONES_M2.md`.
Rework M2 desde cero: `PresenceModel`, `PresencePayload`, `WitchService.handRises` (+ `/zerowitch hand`), `WitchClient.renderHand`, textura `witch_hand.png` + generador. `PresenceSim` 13 OK. Sin compilar en Gradle ni validar en juego.

## Integracion de huellas con el terreno natural (CI 2026-12-11)
Problema (capturas del usuario): las plantillas incluyen el terreno plano, arboles y estanques de todo su rectangulo exportado; el mod trataba cada columna del rectangulo como construccion y salia un rectangulo recto en el bosque.
- `tools/regiones/gen_terrain.py`: `core_mask` calcula las columnas que SI se colocan: lo construido (bloques que no son terreno/vegetacion), huecos interiores cerrados (8), borde a radio irregular 3-7 (ruido determinista); Gran Arbol: solo el conjunto mas grande de copa/tronco; montanas (Mathers, templo): todo lo alto; lagos/puerto: columnas con agua; caminos de Augria sin cambio. Se guardan `core` y `depth` (distancia al borde) en `regions/terrain/*.col.gz` (6 arrays).
- `RegionFilter` (StructureProcessor, solo worldgen natural, no se registra): no coloca bloques fuera de `core`; en las 8 columnas del borde cambia camino/tierra gruesa/podzol por ccesped con ruido (sin linea recta).
- `RegionTerrain`: `topAt`, `fillUnder`, rampa y `reaches` solo consideran columnas `core`; fuera de ellas el terreno natural se une con la rampa (REACH 48). En los cortes de la rampa se repone la cobertura del bioma (cesped/arena) y 3 capas de tierra: ya no quedan franjas de tierra/piedra desnuda.
- `tools/smoke/smoke_vista.py` + trabajo `vista` (commit con `[vista-eula]`, 1 ventana de 128x128 por trabajo, <6 min): lee los .mca y escribe vista cenital y medidas en el registro (el artefacto no se descarga desde el entorno; las imagenes van en base64 en el registro). `smoke_regions.py` y `smoke_integracion.py` comparan solo columnas `core`.
- Resultado en CI (vista cenital, Gran Arbol y Santuario): la huella del arbol es un circulo organico sin cortes rectos; en el Santuario el borde de la plaza es irregular y con cesped. Solo comprobado por render del servidor de CI, NO en el juego.
- Pendiente: `smoke_regions` completo (`[smoke-eula]`, >6 min) sin ejecutar con este cambio; vista de las demas regiones; solo afecta mundos nuevos (las regiones ya generadas no cambian). Fallo previo ajeno: `RbdSim` (cinematicas) hace fallar el paso de pruebas puras de `build`.

## Rework M4 (2026-12-12)
Nuevo paquete `events` (`WorldEventBook` puro, `WorldEventService`), `PackHunt.spawnStalkingPack/findSpot` + calma al morir el lider, `/zeroevento`. `WorldEventSim` 29 OK. Ver `EVENTOS_M4.md`.
### Correccion (2026-12-12): plantillas enteras
- Por peticion del usuario el recorte de huella NO es el comportamiento por defecto: las plantillas se colocan enteras (el bosque del Santuario, el terreno y los arboles son parte de la region). `gen_terrain.py` solo recorta con `RECORTAR_HUELLA=1`. Se mantienen: cobertura en cortes de rampa, cesped en el borde de la plantilla (`RegionFilter`, camino/tierra gruesa/podzol) y, nuevo, `RegionBlending`: tierra/podzol/tierra gruesa del bioma natural pasa a cesped hacia la construccion (ruido, segun la distancia).
- Vista de CI centrada en el borde oeste (`VISTA_AT=w`): Gran Arbol y bosque del Santuario sin linea recta visible en el render; las manchas marrones junto al borde del Gran Arbol desaparecen. Sin comprobar en el juego ni en el resto de regiones.

## Rework M6 parte 1 (2026-12-12)
Audio de la presencia de la Bruja: 3 sonidos originales sintetizados, `WitchSounds`, `WitchAudioMix` (puro), `client/witch/WitchAudio`, `/zerosonido`, latido propio en la mano; `sounds.json` solo anade 3 entradas. `WitchAudioSim` 12 OK. Ver `AUDIO_M6.md`.
- Aclarado de arboles en el borde (`RegionFilter`, `TREES=8`): en columnas sin construccion a menos de 8 del borde del contenido se quitan hojas/troncos por celdas de 7x7 (mas cuanto mas cerca del borde); `col.gz` guarda en `depth` el bit 256 = "sin construccion a 2 columnas". Render de CI (capital real, bordes este/oeste): el bosque denso de la plantilla ya no termina en una pared; sigue habiendo un borde reconocible donde acaba el contenido de las piezas.
- `smoke_vista.py` apunta al punto mas extremo del contenido real (`w/e/n/s`); `snow_forest` esta en el techo del Nether, no se puede renderizar con esta vista (solo lee la region del Overworld).
- Renders de CI hechos de: Gran Arbol, Santuario, capital real (este/oeste/sur), Mathers, templo de Petelgeuse, puerto, ciudad del lago, Augria (capital, torre). Sin comprobar en el juego.

## Rework M2 ampliado (2026-12-12)
`ShadowFigure` (silueta de sombra solo visible para su dueno), `WitchEntities`, modelo/render cliente, 3 sonidos nuevos (`sounds.json` +3 entradas), 3 tipos en `WorldEventBook`/`WorldEventService`, `Rewind` ignora `shadow_figure`. `WorldEventSim` 39 OK. Ver `MANIFESTACIONES_M2.md`.

## Correcciones tras la prueba en juego (2026-12-16)
- Apariciones: ahora son Satella (Bruja de la Envidia) y no una silueta negra: `client/witch/SatellaModel` + `SatellaLayout` (generado por `tools/generar_satella.py`), texturas `satella.png`/`satella_glow.png`. Pelo plateado largo, vestido de sombras con brillo violeta que late ~1 Hz suave, rostro cubierto por sombra, sin piernas (flota). Eliminados `ShadowFigureModel`, `shadow_figure*.png`, `generar_figura_sombra.py`. Id de entidad sin cambios (`shadow_figure`).
- (2026-12-16, 2.a version) Satella rehecha: rostro medio velado (ojos violeta dentro de la sombra), orejas de semielfa, flequillo y mechones, chal, mangas con puños, textura 256x256 (2 texels/unidad; el render escala 1/K).
- Aullido Omen: el servidor solo envia sonidos a <=16*volumen bloques; antes 75 bloques con vol 4 (64) no llegaba. Ahora 55/70 bloques con vol 6 (96).
- Watcher: tras la rata, un aullido de respuesta a ~65 bloques a los 15-27 s y (natural) posible escalada a manada.
- Mano/niebla: `/zerosombra debug` imprime el estado cliente (known, total, nivel, shown, combate, oculto...); los errores de render se registran una vez en el log; la mano ya no se suprime por combate/vida baja.
- Sonido de presencia: solo se oye en oleadas (30-90 s cada 4 min segun olor), entrada ~10 s, salida ~4 s; `WitchAudioSim` actualizado.
- Sonidos de combate de mabestias: `tools/audio/gen_mabeast_combat.py` reescribe wolgarm_attack_1..3, wolgarm_step_run_1..3, wagpig_step_run_1..3, wagpig_impact_1..2 (capas: gruñido + zarpazo + impacto carnoso). No validado de oido.
- Sin compilar en juego ni validado visual/auditivamente; compile-check por CI.
- (2026-12-17, 3.a version) Satella segun la referencia del usuario (imagen de un mod en video): columna alta negra (capucha, pelo y vestido en una masa), rostro blanco con ojos oscuros y boca ambar, dos rombos ambar flotando a los lados del pecho (`gem_r/gem_l`, giran y flotan). ADAPTACION de diseño (no canon): los rombos ambar. Pelo plateado y rostro velado de la v2 descartados por pedido.

## Diálogos del jugador más naturales (18-dic-2026)
- `EchidnaDialogue.Opt` gana el campo `say`: el botón del menú sigue corto, pero el personaje dice una frase más larga y con carácter (desconfianza, miedo, curiosidad). Es el texto del subtítulo y de la futura voz. `CeremonyScript.sayOf`; `TeaCeremony` usa `sayOf`.
- Las frases de Echidna no cambian (tienen audio grabado). Frases del jugador en `tools/voz_jugador/lineas.json` (sincronizadas). Voces aún sin generar. Prueba pura EchidnaSim sin fallos; sin probar en el juego.
- Reescritas con el tono de Subaru (nervioso, sarcástico, humor ante el miedo; frases originales, sin citar la obra). Pausa de Echidna tras la frase: 40-170 ticks según el largo.
- **Voz del jugador (18-dic-2026):** 9 clips generados por el usuario con Fish Audio (voz elegida por él), convertidos a OGG mono 32 kHz normalizado en `sounds/player/` (who, why, scent, death, death_again, trials, closing, wake, leave_early; 6,7-11,8 s). `VoiceTimings.PLAYER` (duración real en ticks), `EchidnaVoice.sayPlayer/stopPlayer` (solo para ese jugador, sonido `echidna.player.<clip>` en sounds.json), `Opt.voice`, `CeremonyScript.voiceOf`. Al elegir una opción suena el clip, sale el subtítulo y Echidna responde cuando termina (clip + 12 ticks). No se tocó ningún otro sonido. Sin oír ni probar en el juego; no verifiqué que cada audio diga exactamente su frase.
- **Menú de diálogo flotante (18-dic-2026):** con el mod en el cliente, las opciones de Echidna cuelgan en el mundo al lado de su cabeza (`DialogueMenuPayload`, `client/DialogueMenuClient`). Se elige mirando una (la mira la resalta) y clic derecho; el cliente manda `/zerotea pick <id>` (misma lógica de servidor). El clic derecho se consume mientras el menú está abierto. Los temas ya hablados salen atenuados (flag `echidna_topic_*`). Sonidos originales `ui.dialogue_move` / `ui.dialogue_pick` (generados con numpy, `sounds/ui/`). Sin el mod en el cliente siguen los botones del chat. La proyección a pantalla es manual (ojo, yaw, pitch, FOV) y asume primera persona. SIN PROBAR en el juego; APIs de 1.21.11 sin verificar listadas en la cabecera de la clase.
- **Diálogos nuevos de Echidna (18-dic-2026):** (1) una frase de reacción al inicio de cada respuesta del menú; (2) si el tema ya se habló, reacción distinta ("otra vez", "insistes…") en quién/por qué/olor/muertes/pruebas; (4) si el menú queda 40 s sin elegir, Echidna habla (`nudge_1..3`, máx. 3 por ceremonia) y vuelve a ofrecer el menú. Son solo texto + subtítulo hasta que existan los clips: `EchidnaDialogue.n(...)` los dobla solo cuando el clip está en `VoiceTimings.CEREMONY`. Textos para generar en `tools/voz_echidna/lineas.json`. Audios existentes sin tocar. EchidnaSim sin fallos; sin probar en el juego.
- **Conversación más fluida (19-dic-2026):** pausas más cortas (`GAP_TICKS` 12→5, mínimos de lectura menores); el menú se abre 18 ticks antes de que termine su última frase (`CeremonyScript.MENU_EARLY`); Echidna ya no se queda quieta: si una frase larga no trae gesto, hace uno según su expresión (pensar/inclinarse/asentir) y, si dura 7 s o más, un segundo gesto a mitad; 5 interjecciones cortas (`inter_*`) entre frases de los bloques largos (texto hasta que haya clip; lista en `tools/voz_echidna/lineas.json`). No se regrabó ni cambió ningún audio existente. EchidnaSim sin fallos; sin probar en el juego.
- **Corrección (19-dic-2026):** en la salida del Jardín la silla de Echidna ya no se retira: la reverencia es sentada y, al irse la silla, ella quedaba flotando. Se quita la llamada `GardenProps.chair(false, …)` de `GardenIntro.directExit`; la silla del jugador ya no se animaba. Además la frase de `wake` pierde el `{n}` para poder grabarla (`wake_01`).
- **Idioma (19-dic-2026):** el mod es 100 % español latino (regla añadida a CLAUDE.md). Revisados los textos Java: el único localismo de España era "Vale" en la frase `closing` del jugador → "Bueno". El audio `closing.ogg` aún dice "Vale": hay que regrabarlo.
- Clips del jugador: recortado el silencio final (~0,35 s cada uno, se deja 0,12 s) y actualizadas las duraciones de VoiceTimings.PLAYER.
- **Voces de Echidna integradas + jugador que habla solo (19-dic-2026):** 23 clips nuevos (reacciones, interjecciones, silencio, wake_01) convertidos a OGG mono 32 kHz con silencio final recortado, en `sounds/echidna/ceremony/` + `VoiceTimings.CEREMONY` + sounds.json. El menú ya no ofrece "Dar las gracias" ni "Irme ya" (redundantes con "Despertar"): los nodos `closing` y `leave_early` siguen en el código pero no se ofrecen; "Despertar" tras haber hablado cuenta como té compartido (igual que `closing`, conserva la etapa TEA_SHARED y la memoria). Nuevo `Beat.speaker`/`EchidnaDialogue.me(...)`: el personaje del jugador comenta mientras Echidna habla (11 líneas `say_*`, subtítulo aqua; suenan solas cuando su clip esté en `VoiceTimings.PLAYER`, mientras tanto solo subtítulo). Lista en `tools/voz_jugador/lineas.json`. EchidnaSim adaptado; sin probar en el juego.
- **Voz de los comentarios del jugador (19-dic-2026):** 12 clips `say_*` integrados (sounds/player, VoiceTimings.PLAYER, sounds.json); `EchidnaDialogue.me` los usa solo. Sin oír ni probar en el juego.
- **Ajuste de UI (19-dic-2026):** sonido del menú más bajo (elegir 0,3, mover 0,18), texto del menú flotante x1,45 con más separación entre opciones, subtítulos x1,4 (ancho de bloque igual). Sin probar en el juego.
- **Subtítulos (25-dic-2026):** texto x1,2 (antes x1,4) y el diálogo ya no se repite en el chat si el cliente tiene subtítulos (`TeaCeremony.hasSubtitles`; el chat sigue como respaldo sin el mod). Tampoco sale la pregunta del menú en el chat si hay menú flotante.
- (2026-12-26, 4.a version) Satella segun 3 referencias del usuario (2 ilustraciones de fans + captura de un mod): capucha negra con interior azul, rostro visible estilo Emilia (cabello lavanda-plateado, flequillo, ojos violeta), hombros descubiertos con adorno dorado, vestido negro, rosas doradas en las caderas, mangas campana con borde festoneado gris-violeta, volante, forro rojo, medias negras y tacones rojos. ADAPTACION de diseño (no canon oficial). Sin validar en juego.
- (2026-12-26, 5.a version) Satella mas alta (~2,4 bloques: torso y piernas mas largos, factor `ShadowFigureRenderer.SIZE` 1.25, hitbox 0.7x2.8) y rostro rehecho: ovalo con menton fino, flequillo en cortinas, ojos violeta grandes con brillo, cejas, mejillas y boca. Sin validar en juego.
- (2026-12-26, 6.a version) Satella vuelve al diseño de la captura del usuario (columna negra alta, rostro blanco con ojos oscuros y boca ambar, dos rombos ambar), a escala 1.25 (~2,4 bloques). Las versiones con capucha/rostro anime/rosas quedan en el historial de git (commits be3d38e y siguientes).
- (2026-12-26, 7.a version) Satella reconstruida como replica del modelo de la captura del usuario: losa negra alta con cabeza ancha y rostro blanco redondeado (ojos negros con brillo, marcas y boca ambar), cuerpo que se angosta con borde roto, hebras colgando y dos rombos ambar en el pecho. 11 partes (`head`, `body`, `low`, `strand_0..5`, `gem_r/l`). Sin validar en juego.
- (2026-12-26, 8.a version) Satella reconstruida con medidas tomadas de la captura del usuario (proporciones 200:86:56:52 px; mascara de 15x13 texels muestreada de la imagen en `tools/satella_mask.json`): cabeza 16x24, cuerpo 25x44 con bordes escalonados (11 rebanadas), rombos naranja a ±6 unidades y 31 bajo la coronilla; ~3,6 bloques de alto (`SIZE` 1.0, K=1, hitbox 1.6x3.8). Sin validar en juego.
- (2026-12-26, 9.a version) Satella: mascara menos palida (tono gris-lila) y aura violeta: brillo violeta tenue en toda la figura y dos capas aditivas infladas (x1.07 y x1.16, la exterior mas tenue) con textura `satella_aura.png`, que laten con el mismo pulso suave (sin destellos). Sin validar en juego.
- (2026-12-26, 10.a version) Oscuridad de la serie en la aparicion de Satella: (1) tentaculos/manos de sombra (2 laterales + 2 traseros, 3 segmentos + mano, con oleaje retardado); (2) corazon violeta en el pecho y latido "lub-dub" cada 1 s (`witch/Heartbeat`, suave, brillo 0,6-1,0; el aura respira 2,5 %); (3) particulas de sombra (polvo oscuro que sube, humo negro que se arrastra por el suelo, chispa violeta rara) solo para su dueño (`client/witch/ShadowFx`, gancho `ShadowFigure.clientTick`); (4) oscurecimiento local de pantalla al acercarse (radio 40 bloques; `ShadowVeil.presence`, maximo 12 %, respeta `/zerosombra`, combate y cinematicas; funciona aunque no haya olor). Tests: `HeartbeatSim`. `/zerosombra debug` muestra `cercaniaAparicion`. Sin validar en juego.
- (2026-12-26, 11.a version, tras capturas y log del usuario) Diagnostico del log: `/zerosombra debug` dio `intensidad=0` y `oculto=true` (combate): la sombra visual y la mano estaban desactivadas por la config del usuario (`witchShadow=0`), no por un fallo de dibujo; ahora se muestra un aviso en la barra de accion (una vez por sesion) si se activa una aparicion/mano con la intensidad en 0 (`/zerosombra 100`). Satella mas delgada (cabeza 11x9, cuerpo ~17x9; antes 16/25x12; mascara remuestreada a 11 columnas) y sin etiqueta de nombre (antes mostraba la clave `entity.mzcheckpoint.shadow_figure`; añadida traduccion "Satella"). Sin validar en juego.
- (2026-12-26, 12.a version) CAUSA de que en el juego no se vieran la mascara ni los rombos (capturas del usuario): las dos capas "aura" infladas (x1.07/x1.16, render aditivo con escritura de profundidad) se dibujaban antes que el modelo y tapaban sus caras. Eliminadas (y `satella_aura.png`). El aura violeta ahora es el brillo de la textura (mas intenso) + chispas violeta frecuentes (`ShadowFx`). El latido sigue animando el brillo. Sin validar en juego.

## Motor cinematográfico, fase 1 (26-dic-2026, rama `feature/motor-cinematico`, backup `backup/pre-motor-cinematico`)
- Estudio de Immersive Cinematics 0.4.0 (MIT) y auditoría de nuestro sistema: ver `MOTOR_CINEMATICO.md`.
- Núcleo puro nuevo `com.mzcheckpoint.direct` (Ease, Pose, Track, PosFn/Spline/Orbit, Spring3, Handheld, Shot, Sequence, CameraGuard) + `tools/com/mzcheckpoint/direct/DirectorSim.java` (89 comprobaciones).
- Cliente `client/direct/DirectorClient` + demo `DirectorDemo` (`/zerocine demo|stop`), mixins `DirectorCameraMixin` y `DirectorFovMixin` (nuevos; solo dos líneas añadidas a `mzcheckpoint.mixins.json`, una a `fabric.mod.json`).
- No se tocó ninguna cinemática existente, ni Return by Death, Santuario, Jardín, Culto de la Bruja ni Ballena Blanca. Sin probar en el juego.
- (26-dic-2026) `MOTOR_CINEMATICO.md`: documentado cómo ocultar el HUD sin romper interfaces y las limitaciones de cámara distante, sonido y sincronización. Solo documentación; fase 1 aprobada para evaluación, migraciones NO autorizadas.
- (26-dic-2026) Motor cinematico, correcciones tras la prueba en juego: (1) se oculta la mano/objeto en primera persona (`DirectorHandMixin`, solo con escena activa); (2) se ocultan los elementos de HUD de vanilla con `HudElementRegistry.replaceElement` (lista explicita; chat y pantallas intactos; sin `hideGui`); (3) se bloquean movimiento/mirada/clics durante la escena (`KeyMapping.releaseAll` + vista congelada al inicio de cada tick, mismo patron que GardenIntroClient). Salidas: saltar/agacharse 3 veces en 1,5 s (o mantener), Esc, dano, muerte, cambio de nivel, desconexion, `/zerocine stop`. Sin verificar en juego.
- (26-dic-2026) Motor cinematico, paso 1 de la migracion (infraestructura; las tomas NO cambian): `DirectorClient` ofrece `hold(owner, hud, mano)` / `release(owner)` / `pollSkip` para otros clientes. (a) Jardin (`GardenIntroClient`, `GardenExitClient`): el HUD se oculta con el motor en vez de `hideGui` (sin estado guardado que pueda quedar escondido); la mano con el colgante sigue visible; tiempos, sonidos, acks, portal, puertas y posiciones intactos; el Jardin no gana gesto de salto (sus timeouts y ABORTED ya existian). (b) Escenas de la Ballena (`SceneClient`, solo lado cliente; `leviathan/` y `SceneBuilder` intactos): mano y HUD ocultos, controles liberados y vista congelada, y saltar/agacharse 3 veces en 1,5 s salta a la toma final de devolucion (o termina si no hay). `WhaleIntroClient` no se toca (por diseno solo gira la vista y no bloquea). Mientras se muestra un `hold`, tambien se ocultan los mensajes del chat. Sin verificar en juego.
- (26-dic-2026) Motor cinematico, paso 2 (primera escena, opt-in): `GardenEntryEngine` reproduce la camara de la entrada al Jardin con el motor (mismas 4 tomas, tiempos y encuadre: la geometria se MUESTREA de `GardenEntryTimeline.shot`) y agrega resorte en la mirada, handheld suave y morph de 0,35 s en los 3 cortes. Activar con `/zerocine jardin motor` (volver con `/zerocine jardin clasico`); por defecto sigue la camara clasica, que tambien es el respaldo si el motor falla. Solo camara; sonidos, efectos, acks y mundo intactos. Sin verificar en juego.
- (26-dic-2026) Motor cinematico, paso 2 completo (todo opt-in, la camara clasica sigue por defecto y es el respaldo): (a) Entrada al Jardin: `GardenEntryEngine` ahora MUESTREA la camara clasica a pasos de tiempo iguales (`SampledSequence` + `TimedPath`), asi posicion y mirada coinciden con la clasica en cada instante (la primera version re-temporizaba por longitud de arco; corregido); suma handheld suave y morph de 0,35 s en los 3 cortes. (b) Salida del Jardin: `GardenExitEngine` (tomas A/B/C sentado, muestreadas de `GardenExitClient.seated`, que se extrajo sin cambiar su logica; cortes duros porque la escena ya los marca con su flash; el despertar en el suelo sigue con la camara clasica). Se activan con `/zerocine jardin motor|clasico`. (c) Escenas de la Ballena: `WhaleSceneEngine` convierte cada toma del `SceneScript` (camara y punto de mira vivos, siguen a la ballena) en una toma del motor con resorte en la mirada y handheld/trauma en lugar del temblor de senos; la toma final de devolucion, la colision de camara, el empuje fuera del cuerpo de la ballena, los fundidos, destellos, barras y titulo siguen siendo los de `SceneClient`. `/zerocine ballena motor|clasico`. Solo cliente; `leviathan/` y `SceneBuilder` intactos. `WhaleIntroClient` sin cambios (solo gira la vista). Sin verificar en juego.

## Laderas que continúan fuera del recorte (25-dic-2026)
- Problema: las montañas y lomas cortadas en el borde del rectángulo exportado (templo de Petelgeuse, borde de la aldea del Santuario, Augria, capital) terminaban en pared o en una rampa recta.
- `worldgen/MountainSlope` (puro): desde las columnas del borde que quedan más de 12 bloques sobre el suelo base baja una ladera irregular (pendiente 0,75, hasta 96 bloques). Solo sube terreno; la huella de las construcciones no cambia.
- `RegionTerrain.mountainSide` la aplica después de la rampa. `RegionLayout` guarda `.slope`: las regiones ya generadas no se alteran.
- Probado: `MountainSlopeSim` (datos del templo, terreno plano) y compilación en CI. Sin probar en el juego. El preset "RezeroMap (prototipo)" no cambia.

## Video del Jardín (prototipo, 23-dic-2026)
- `/zerovideo`: 48 fotogramas filmados en el Jardín real y reproducidos a 24 FPS. No toca la entrada actual. Detalle en VIDEO_JARDIN.md.

# Integración con el modpack, primera parte (2026-12-25) — SIN compilar contra Minecraft ni probar en el juego
- **Biomas de Biomes We've Gone:** TerraBlender solo actúa sobre `MultiNoiseBiomeSource`; con la fuente propia, el Overworld de "RezeroMap (regiones)" quedaba sin biomas de BWG (confirmado en el `latest.log`). El preset ahora usa `minecraft:multi_noise` con la lista `mzcheckpoint:overworld_regions` como marca. **Solo mundos nuevos**; los existentes conservan su fuente anterior. El preset del templo (`rezero_proto`) no se tocó.
- `RegionRules`: biomas de BWG permitidos por región (decisión de diseño, no canon).
- **Estructuras ajenas:** las de superficie (vanilla y mods) no nacen sobre las regiones ni a menos de 128 bloques (`RegionKeepOut`). Las subterráneas siguen igual. El radio del Gran Árbol (`BattleKeepOut`) ahora también vale para otros mods. Solo afecta chunks sin generar, también en mundos existentes con preset de regiones.
- Prueba pura nueva: `RegionKeepOutSim`.
- **Niebla de Lifaus con Sodium:** Sodium dibuja el terreno con su propia copia de la niebla. `LifausFogPlugin` ahora la reemplaza al entrar a `SodiumWorldRenderer.setupTerrain` (Sodium 0.8.15; sin dependencia de compilación). Probado fuera del juego contra su `FogParameters`; falta verlo en el juego.
- **Configuración:** `config/mzcheckpoint-mundo.properties` (se crea solo): protección y margen, mods sin bloqueo, distancias de ubicación y biomas extra o quitados por construcción. Las regiones son únicas, así que no hay "frecuencia". La intensidad de la niebla no es configurable (es parte del combate).
- (2026-12-26, 13.a version, en main) Satella: eliminados por completo los tentaculos y manos de sombra (pedido del usuario); la mascara pasa a ser una pieza propia (`mask`, caja de 11x13x1 delante de la cabeza) porque en el juego la cara frontal de la cabeza se veia como un rectangulo oscuro uniforme (los rombos, que son piezas propias, si se veian bien); particulas de sombra mas pequeñas y menos frecuentes (parecian pixeles rotos). Sin validar en juego.

## Pestaña de modo creativo
- `CreativeTab.java`: pestaña "Zero Checkpoint" con todos los ítems y bloques del mod. Sin compilar ni probar.

## Priestella en RezeroMap
- Se genera en el preset `rezero_map`, con el centro a 13000-18000 bloques de 0,0 (`PriestellaSite`, guardado en `mzcheckpoint/priestella.properties`). `/rezero priestella` muestra dónde.
- Allí conserva el bioma natural (sin agua turquesa propia). Sin compilar ni probar.

## Satella v14 — modelo nuevo segun la hoja de referencia (M2)
- `tools/generar_satella.py` reescrito: bruja con capucha (ribetes violeta), cabello plateado-lavanda con flequillo y dos mechones largos, ojos violeta, broches dorados en el cuello, tunica larga acampanada, mangas de campana con manos palidas, capa trasera. ~2,2 bloques (hitbox 0,9×2,4). Sin mascara, rombos, tentaculos ni manos de sombra. ADAPTACION de diseño (no canon oficial).
- **Causa probable de que no se viera la textura base:** `satella_glow.png` era opaca en todo el modelo y la capa `eyes` la dibujaba encima. Ahora el brillo usa alfa (solo ribetes/ojos). No verificado en el juego.
- `SatellaModel.setupAnim`: balanceo de cabello/capa/mangas. Latido y particulas se mantienen. Compilacion: pendiente de CI.
- (26-dic-2026) Diseno (solo documentacion, sin codigo): `DANO_LOCALIZADO_ETAPA1.md`, sistema de dano localizado por partes del cuerpo v2 (extremidades permanentes, desangrado, Return by Death sin deshacer lesiones permanentes, dos capas de estado, compatibilidad con Punchy Moves como caja negra y arbitro de camara). El JAR de Punchy Moves no se inspecciono (licencia ARR); el proyecto no lo integra hoy. Sin compilar ni probar.

## Satella v15 — textura y modelo proyectados desde la hoja de referencia (M2)
- Pedido del usuario: debe ser exactamente como la hoja. `tools/generar_satella.py` ahora **muestrea** cada cara de cada caja desde las vistas de la hoja (`tools/satella_referencia.png`: frente, espalda, perfil, primer plano del rostro), asi la textura reproduce el diseño (capucha, cabello lavanda con flequillo, ojos violeta, broches dorados, ribetes violeta, manos palidas). El panel "Textura" de la hoja es una ilustracion, no un UV utilizable; por eso se proyecta desde las vistas.
- Geometria: cabeza/capucha, dos mechones largos, hombrera ancha, torso, falda en dos tramos acampanados, mangas largas; 35 unidades de alto (~2,2 bloques). Atlas 512×512 (K=4). Brillo (glow) con alfa solo en ribetes/ojos violeta.
- Limites: las cajas no reproducen la silueta trapezoidal ni la capucha ahusada de la hoja exactamente. Sin validar en el juego; compilacion pendiente de CI.

## Satella v16 — silueta por tramos (M2)
- Pedido: identica a la hoja, sin la restriccion de cajas unicas. La capucha, la falda y las mangas se parten en tramos (cajas apiladas) cuyo ancho/profundidad sigue la silueta medida en frente y perfil de la hoja (capucha ahusada, falda que se abre, mangas en escalera con la mano palida). El rostro y la capucha se muestrean del primer plano; el resto, de frente/espalda/perfil. 24 piezas, atlas 512×512. Sin validar en el juego; compilacion pendiente de CI.

## RezeroMap como mundo por defecto
- `data/minecraft/worldgen/world_preset/normal.json` reemplaza el preset "Predeterminado" con las regiones de RezeroMap (incluida Priestella). Solo afecta a mundos nuevos. Sin compilar ni probar.

## Cueva del Culto (Petelgeuse)
- Nueva cueva en mundos de regiones. Ver `CUEVA_PETELGEUSE.md`. Sin compilar ni probar.

## Puertas del Santuario (2026-12-27)
`TombDoor`: el modo creativo ya no abre ni salta la puerta de la tumba (solo "granted" o espectador). `SanctuaryDoor`: ya no ignora a jugadores creativos y se cierra mientras el lugar iluminado está activado y haya un portador del colgante dentro. Causa probable: pruebas en creativo (no confirmado). Compila en CI; no probado en el juego.

## Manual de poderes en la Enciclopedia y ropa de Subaru (sin compilar ni probar en el juego)
- Categoría Magia: capítulos sobre ranuras y comandos, las tres formas de la Codicia, Pereza, factores, maná y puerta, Od, hechizos, espíritus, protecciones divinas y atributos. Se pueden leer desde el principio (`EncyclopediaGuides`).
- Se actualizaron las fichas antiguas de «factores» y «habilidades».
- Ropa de Subaru: la textura de 64x64 era para un modelo propio del mod original y se veía estirada. Se recompuso al formato de armadura 64x32 (`tools/convertir_ropa_subaru.py`). La capucha no se dibuja (la armadura de pecho no cubre la cabeza).

## Escaleras tapadas en Valdoria (sin compilar ni probar en el juego)
- Posada: las paredes de las habitaciones tapaban la escalera de mano; no se llegaba a los dos pisos altos.
- Posada: la cocina ya no encajona el acceso a la escalera en la planta baja.
- Torre de guardia: la escalera se apoyaba en ventanas de panel en 3 tramos; se corrió un bloque.
- Casas: la chimenea quedaba pegada a la escalera; se separó un bloque.
- Priestella: sin cambios; una simulación de casas, refugios, Torres del Tiempo y Ayuntamiento no encontró el bloqueo (2 casas de 6.181 sin subida).

## Sonidos originales de hahueuh (repositorio privado)
- Los 14 efectos sintetizados se reemplazaron por los archivos originales del mod. Varios son audio de Re:Zero hecho por terceros: no publicar el repositorio ni el JAR con ellos. Se quitó `tools/generar_sonidos_port.py`.

## Menús, Libro de la Sabiduría y efectos (sin compilar ni probar en el juego)
- **Libro de la Vida** (tecla K): habilidades y ranuras, atributos, magia y protecciones. H oculta la lista de habilidades.
- **Paneles:** aliados de Cor Leonis (quitar, modos y ataques entre aliados), espíritus (invocar o romper pactos), teletransporte por coordenadas (no sale ni entra en zonas protegidas; máximo 1000 bloques y el maná que alcance).
- **Libro de la Sabiduría:** copias ligadas (peligro, vida, información), hechizos guardados de un solo uso y encantado eficiente.
- **Efectos:** estacas de Minya y El Minya, anillo de Ul Minya, agujeros negros, E.M.M./E.M.T. y sello de Ol Shamak, con las texturas originales.
- No se portaron: Subaru NPC, razas, edad, miasma, Domain, Phoenix ni el Return by Death de hahueuh.

## Animaciones originales de hahueuh (sin compilar ni probar en el juego)
- Keyframes copiados tal cual (`client/anim`): Puck (4), Beatrice (2), manos invisibles (reposo, puño, agarre), agujero negro y sello.
- Las manos usan el modelo, el tentáculo y la textura originales; el agujero negro, el sello, el anillo y las estacas, sus modelos (`EffectModels`). Ul Minya suma la columna de luz al cerrarse.
- Beatrice se sienta cuando su compañero se agacha. El paquete de las manos ahora indica si están agarrando.
- Diferencias con el original: la trayectoria de las manos es la de este mod, sin el borde violeta; E.M.M./E.M.T. es un cilindro, no su capa sobre el cuerpo.

## Eliminación de los sistemas de poderes de hahueuh (sin compilar en local ni probar en el juego)
- Por orden del usuario se borraron: protecciones divinas, magia/maná/Od, espíritus y contratos, autoridades (Pereza, Codicia), Factores de Bruja y Caja del Sabio, atributos entrenables, poderes de mobs, menú Libro de la Vida, Libro de la Sabiduría/Memorias del Mundo, sus comandos (`/zeropower`, `/zeromagia`, `/zeroespiritu`, `/zerosin`, `/zerobendicion`, `/zerocodicia`), sonidos `port.*`, texturas, modelos, recetas, tipo de daño `sloth`, claves de idioma y simulaciones de `tools/`.
- Se conservan: Guiltywhip, Morningstar, objetos del arsenal, Espada del Dragón Reid, Puck y Beatrice.
- Puck y Beatrice ahora son solo aliados que siguen a su dueño (no atacan, no se guardan). Se invocan con `/zeroaliado puck|beatrice|despedir` (solo admin).
- La Espada del Dragón ya no exige ser Santo de la Espada; basta con un rival digno.
- La Caja del Sabio se quitó porque solo servía para los Factores de Bruja (decisión mía).
- Enciclopedia: se quitaron hojas/entradas de esas mecánicas y las guías.
- Los mundos viejos conservan datos huérfanos de estos sistemas; se ignoran.

## Fauna y ecosistemas (sin compilar, sin probar en el juego, sin commit)
Paquete nuevo `com.mzcheckpoint.fauna` (+ `client/fauna`). Respaldo previo de `src/` fuera del repo (`/home/claude/respaldo_fauna_1104`). No se tocó Return by Death ni se reemplazó ningún sistema: el ecosistema de sitios (`ecosystem/`) y los Mabeasts siguen igual; solo se añadió una línea en `Wolgarm.registerGoals`.
- **Especies (6, adaptaciones propias; solo el Dragón Terrestre es un concepto de Re:Zero)**: Ciervo de Hojarasca, Liebre de Musgo, Perdiz Rayada, Zorro de Ceniza, Dragón Terrestre, Rana Centella (rara). Datos en `Species`, números puros en `FaunaRules`.
- **Necesidades y ritmo**: hambre, miedo, personalidad fija por individuo (audacia desde el UUID), hogar/territorio. Activos de día, de noche o al amanecer/atardecer; la lluvia manda a refugio (todos menos la rana); duermen/descansan (pose `M_REST`). Forrajeo real (comen pasto/helechos con baja probabilidad, nunca en zonas protegidas; la perdiz picotea). Migración del líder de manada (se hacinan, no hallan comida o viven con miedo) y manadas sin estado (líder = menor UUID cercano).
- **Depredación e interacciones**: el zorro caza liebres y perdices cuando tiene hambre; todos huyen del Wolgarm; el Wolgarm caza ciervos/liebres/perdices si no hay jugadores cerca (`WolgarmPrey`); el dragón avisa (rugido, pisotón) y solo ataca si el intruso sigue acercándose.
- **Domesticación por especie**: ciervo/liebre/perdiz se *acostumbran* (regalos de comida, dejan de huir de ese jugador; con confianza alta se pueden criar; la perdiz acostumbrada pone huevos); zorro y dragón pueden *vincularse* a UN dueño (confianza 100 + agachado, sin armas, sin peligro cerca; dragón además de día y sin lluvia y con ≥50 % de vida). Compañeros: te siguen, defienden al dueño, `Shift + clic vacío` = quedarse/seguir; el zorro marca con brillo a Wolgarm/ratas cerca del dueño. Golpearlos baja la confianza y puede romper el vínculo. Rana: no domesticable. Los Mabeasts existentes no cambian (no se domestican).
- **Población** (`FaunaService`): sin spawn aleatorio de vanilla. Cada 5 s, para un jugador por vez, mira un punto en un anillo de 28–64 bloques; si el bioma sirve a una especie y hay menos individuos que el cupo del hábitat (conteo en vivo), coloca una manada. Tope por jugador (36), exceso eliminado lejos de los jugadores (nunca vinculados ni con nombre). Nada se simula en chunks sin cargar. No coloca en zonas de `EcoProtection` (Santuario), perímetros de cristales, cerca de aldeanos ni de construcciones (madera/puertas/vallas en una rejilla). La rana solo de noche, junto al agua y con lluvia o pantano, con probabilidad baja.
- **Return by Death**: `FaunaEntity` implementa `RewindAware` (hambre, confianza, dueño, quedarse, hogar, edad): al restaurar no se pierden vínculos ni se duplican crías (el cupo cuenta entidades vivas).
- **Modelos/animaciones (GeckoLib 5.4.4, dependencia obligatoria)**: `tools/art/gen_fauna_models.py` genera por especie `assets/mzcheckpoint/geckolib/models/entity/<id>.geo.json`, `.../animations/entity/<id>.animation.json` (idle, walk, graze, rest, alert, attack; la perdiz también run) y `textures/entity/<id>.png` (+ `glint_frog_glowmask.png`). Se pueden rehacer en Blockbench y reemplazar sin tocar código.
  - **Verificado leyendo el código fuente real** (repo `bernie-g/geckolib`, rama 1.21.11, commit `9b6862d` = 5.4.4; sin compilar): artefacto `software.bernie.geckolib:geckolib-fabric-1.21.11:5.4.4` en `https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/` (así quedó en `build.gradle`; se quitó la coordenada de Modrinth, que no se pudo verificar); imports y firmas de `GeoEntity`, `AnimationController` (`(String, int, AnimationStateHandler)`, `triggerableAnim`), `RawAnimation`, `PlayState` (`animation.object`), `AnimationTest`, `GeoEntityRenderer`/`GeoRenderState`/`RenderPassInfo`/`BoneSnapshots` (`renderer.base`), `AutoGlowingGeoLayer` (`renderer.layer.builtin`); rutas de assets (`geckolib/models|animations/entity/<id>`); signos: el cargador niega x/y de rotaciones de huesos y cubos y también x de pivotes/origen, y la animación niega x/y de rotación y x de posición, por lo que el mapeo del generador (rotaciones sin cambio, pivote `[x, 24-y, z]`, dy de posición negado) coincide con lo que hace el motor al convertir desde la convención Java.
  - **Controladores** (`FaunaEntity#registerControllers`): `body` (transición 5 ticks; modo sincronizado → rest/sit, graze, alert, o idle/walk/run según movimiento; `RawAnimation` estáticas reutilizadas, así que GeckoLib no reinicia por llamadas repetidas) y `attack` (disparada con `triggerAnim` desde `doHurtTarget` en el servidor; ya no existe el modo `M_ATTACK`).
  - **Cliente** (`FaunaClient.FaunaRenderer`, una instancia por especie, 6 registros desde `FaunaService.TYPES`): seguimiento de cabeza sumado a la animación (hueso `head`; el dragón reparte entre `neck`, `neck2` y `head`), escala visual de crías multiplicando por `ageScale` (el hitbox no se toca), brillo de la Rana Centella con `AutoGlowingGeoLayer`.
  - **Dependencia obligatoria**: `fabric.mod.json` `depends: geckolib >=5.4` y `FaunaEntity implements GeoEntity`, así que no puede ser opcional. Consecuencias: cliente y servidor necesitan el jar de GeckoLib 5.4.4 (hay que incluirlo en el modpack; no va embebido), el build necesita acceso a Cloudsmith, y sin GeckoLib el mod entero no carga. Alternativa no implementada: Jar-in-Jar (`include`).
  - **SIN verificar (nada compilado ni probado en juego)**: que todo compile (en especial la inferencia genérica `FaunaRenderer<R extends LivingEntityRenderState & GeoRenderState>` y que `Mth.DEG_TO_RAD`/`LivingEntityRenderState.ageScale/xRot/yRot` existan con esos nombres en 1.21.11); que `getAgeScale()` valga 0,5 en crías y que el hitbox de cría sea el de vanilla (no hay fuentes de Minecraft aquí); el signo y rango del seguimiento de cabeza; que `adjustModelBonesForRender` se llame después de aplicar las animaciones; que las poses se vean bien (el `dy=40` del reposo de la perdiz es un hack); que `setAndContinue` con `isMoving()` distinga bien caminar/quieto según el umbral de GeckoLib.
- **Comando admin** `/zerofauna lista | info | generar <especie> [cantidad]`.
- Botín en `data/mzcheckpoint/loot_table/entities/`. Idioma en es_es/en_us.
- **Perfeccionamiento de fauna (segunda ronda, sin compilar ni probar)**:
  - **Estados y animaciones**: nuevo modo sincronizado `M_RUN` (huida o persecución; lo activan las metas de huida y el objetivo de ataque, con margen de 10 ticks para no enviar paquetes de más). Animaciones nuevas: `run` (ciervo y zorro al galope; liebre, perdiz y dragón) y `sit` (zorro y dragón, cuando se les ordena quedarse). La rana no corre: su caminar es el salto. Los claves usan interpolación `catmullrom` (16 por segundo) en vez de lineal, y la velocidad del ciclo sigue la velocidad real (`walkAnimation.speed()`); las crías caminan 25 % más rápido. Los JSON de animación se escriben compactos (~740 KB en total).
  - **Alerta**: antes solo el dragón usaba `M_ALERT`. Nueva meta `FaunaGoals.Watch` (las otras cinco especies): si un extraño o un Wolgarm está cerca pero aún no lo bastante como para huir, se queda quieto mirándolo 2–3 s (enfriamiento de 15 s). Si se acerca más, las metas de huida (mayor prioridad) toman el control.
  - **Cabeza**: además del seguimiento de la mirada, `LookAtPlayerGoal` para jugadores (10 bloques) y para otras criaturas (`Mob`, 8 bloques, poca frecuencia). El render atenúa la cabeza según el cuerpo: durmiendo o sentado casi no se mueve, pastando solo gira de lado. Crías: cabeza 1,35× (visual). Reacción a ruido (aproximada): Minecraft no da a los mods un evento de sonido, así que `Watch` también se activa si una criatura (que no sea fauna) fue herida en los últimos ticks a ≤12 bloques, es decir, una pelea cerca. Retorno suave: el cliente suaviza los ángulos de la cabeza con una exponencial independiente de los FPS (`smoothYaw/smoothPitch`, solo cliente), así que la cabeza llega y vuelve a la posición natural sin saltos. Sin verificar: nombres de campos (`yHeadRotO`, `yBodyRotO`, `yBodyRot`, `xRotO`) y que se vea bien.
  - **Sonidos propios**: `tools/art/gen_fauna_sounds.py` sintetiza desde cero (voz aditiva, formantes, ruido filtrado; no se usó ningún sonido de vanilla ni ajeno) 94 archivos `.ogg` en `assets/mzcheckpoint/sounds/fauna/` (voz, herido, muerte, alerta, paso, comer, descanso y ataque para zorro y dragón; 1–3 variantes cada uno). Eventos `mzcheckpoint:fauna.<especie>.<evento>` en `sounds.json` (con subtítulos es/en) y registrados en `FaunaSounds`. `FaunaEntity` los reproduce: voz o respiración de descanso, herido, muerte, pasos, comer (pastando, regalo), alerta (al entrar en `M_ALERT`) y ataque. Se quitaron los sonidos de Ravager del dragón. **Los .ogg no se pudieron escuchar**: solo se comprobó que no hay NaN, que el nivel es razonable y la duración; el timbre real puede necesitar ajustes y se puede regenerar o reemplazar con grabaciones propias.
  - **Enciclopedia**: seis entradas nuevas en el bestiario con ficha de seis pestañas que se desbloquean una a una (`encyclopedia/FaunaLore`): Encuentro (al ver al animal), Observación (12 s mirándolo a ≤20 bloques con línea de visión), Conducta (verlo en 3 actividades distintas), Alimento (verlo pastar o darle comida), Hábitat (45 s de observación) y Especial (ciervo: ver 3 juntos; liebre: verla huir asustada; rana: verla de noche; perdiz: presenciar un huevo; zorro: que marque Mabeasts para su dueño; dragón: unirse a él). Las pestañas sin descubrir muestran `???` y una pista de *cómo* descubrirlo, nunca de *qué* hay. Claves `know/<especie>/<aspecto>` en el mismo conjunto del jugador (`EncyclopediaState.add` las acepta); aviso en pantalla al desbloquear; `desbloquear_todo` las incluye. Servicio `FaunaLoreService`: una pasada por segundo por jugador, solo sobre fauna a ≤20 bloques; contadores en memoria (se pierden al desconectar, lo desbloqueado no).
  - **Rendimiento/compatibilidad (revisión estática)**: 2 controladores por entidad (el de ataque devuelve STOP sin animar), `MODE` se sincroniza solo al cambiar, tope de 36 animales por jugador, `Watch` consulta cada 10 ticks y solo si pasó el enfriamiento, nada visual en el servidor (cabeza, escala, brillo y velocidad de ciclo son del cliente). Servidor dedicado: las clases de render están solo en `client/` y los assets de GeckoLib viajan en el jar; GeckoLib debe estar también en el servidor.
  - **SIN verificar (además de lo anterior)**: compilación (en especial `playStepSound(BlockPos, BlockState)`, `getVoicePitch()`, `walkAnimation`, `DataTicket.create`, `BoneSnapshot.setScale`); que las poses `run` y `sit` se vean bien (sentado y galope se diseñaron por fórmula, sin verlas); que catmullrom cierre bien el bucle; los umbrales de observación; que la ficha 3D de la enciclopedia dibuje bien el renderer de GeckoLib; que `tools` de simulación de la enciclopedia (si cuentan entradas) sigan pasando.
- **Pendiente**: reacción a sonidos reales (hoy es una aproximación por peleas cercanas), más Mabeasts nuevos, montar al dragón, registrar como zonas protegidas Priestella/Valdoria/cueva de Petelgeuse/Culto/Ballena (no hay zonas registradas ni coordenadas que inventar), escuchar y afinar los sonidos, revisar los modelos en Blockbench, comprobar en juego tamaño de crías, cabeza y poses, pruebas puras (`FaunaRules` está listo para una simulación).

### Dragón: nuevo modelo, silla y carruaje (sin compilar, sin probar en el juego)
- **Modelo**: `land_dragon` ahora es bípedo y emplumado (cuello en S, pico, cresta, brazos con garras, cola con pluma) con hueso `saddle` que solo se dibuja con silla. Nuevo `dragon_carriage` (modelo, animaciones `roll`/`idle`, textura y máscara de brillo para los faroles). Todo generado por `tools/art/gen_fauna_models.py`. Hitbox del dragón 1,4 × 2,2. Solo se vieron renders aproximados propios, no el juego.
- **Silla** (`dragon_saddle`, crafteable): solo el dueño con vínculo la pone (clic derecho); tijeras la quitan; mano vacía (sin Shift) monta; Shift + mano vacía sigue siendo sentar/seguir. Se guarda (`Saddled`), vuelve con Return by Death y suelta la silla al morir. Dirección: WASD, correr = sprint.
- **Carruaje** (`dragon_carriage`, entidad `DragonCarriage`, crafteable): se coloca en el suelo; el dueño con Shift + mano vacía lo engancha al dragón con silla más cercano (≤10 bloques) o lo desengancha. 1 conductor + 4 pasajeros. El conductor elige: en el pescante del carruaje (el dueño lo ocupa si está libre) o sobre el dragón. Montado en el dragón, el carruaje lo sigue a 5 bloques; en el pescante, el carruaje se maneja (W/S, A/D) y el servidor coloca al dragón delante. Sin conductor, sigue al dragón.
- **Sin verificar** (no hay jars de Minecraft aquí): `getPassengerAttachmentPoint`, `EntityType.Builder#passengerAttachments`, `getRiddenInput/getRiddenSpeed/tickRidden`, `canAddPassenger`, `dropCustomDeathLoot`, `Item#useOn`, alturas de asiento (salen del modelo, sin ajustar en el juego), animación de patas del dragón cuando lo arrastra el carruaje, comportamiento de las metas de IA con jinete.
- **Limitaciones conocidas**: el enganche es una regla de distancia entre dos entidades (la lanza no es una unión física); el modelo del carruaje sobresale de su hitbox (puede recortarse si solo se ve la lanza); los pasajeros de la cabina quedan dentro del modelo cerrado; sonidos de la fauna sin escuchar.

### Revisión de silla, montura y carruaje (sin compilar, sin probar en el juego)
- **APIs verificadas** en los javadocs de Yarn 1.21.11 (nombres Yarn → Mojang): `getPassengerAttachmentPos(Entity, EntityDimensions, float)` protected → `getPassengerAttachmentPoint`; `getControlledMovementInput(Player, Vec3)` → `getRiddenInput`; `getSaddledSpeed(Player)` → `getRiddenSpeed`; `tickControlled(Player, Vec3)` → `tickRidden`; `canAddPassenger(Entity)` protected; `getControllingPassenger()` devuelve `LivingEntity`; `dropEquipment(ServerWorld, DamageSource, boolean)` → `dropCustomDeathLoot`; `EntityType.Builder#passengerAttachments(float...)`; `SpawnReason.SPAWN_ITEM_USE`; `ItemUsageContext` (getBlockPos/getSide/getPlayer/getStack/getWorld). Los nombres Mojang se deducen de esa correspondencia: no hay jars para comprobarlos.
- **Sustituidas por no verificables**: `teleportTo(x,y,z)`, `Mth.approachDegrees` y `Vec3.directionFromRotation` (ahora `setPos`, giro con `wrapDegrees/clamp` y vector propio).
- **Carruaje**: cabina hueca y más alta (interior 1,5 bloques), ventanas abiertas y dos bancos: los pasajeros se ven y no atraviesan el modelo; asientos recalculados desde el modelo. Hitbox 1,7 × 2,7. Remolque más estable: tirón limitado por tick, siempre baja un poco para asentarse, giro suave y, si queda atascado más de 20 ticks a más de 8 bloques, se recoloca detrás del dragón.
- **IA del dragón con jinete**: con jinete se detiene la navegación y se borra el objetivo cada tick; arrastrado por el carruaje usa `NoAI` solo temporalmente (nunca se guarda). El control real del movimiento con jinete lo decide el cliente del jugador (como un caballo).
- **Return by Death**: la silla viaja en el estado del dragón; el carruaje guarda dueño, dragón enganchado y conductor. Los ocupantes no se vuelven a montar (la restauración no lo hace): el asiento del conductor se libera solo si el conductor ya no está. Un carruaje o una silla creados después del checkpoint desaparecen, y los de antes vuelven.
- **Dragón**: gorro de cuero ahora una banda fina; cola de reposo casi horizontal (≈ -2° y -3° en el archivo).
- **Sin corregir**: el recorte en cámara cuando solo se ve la lanza (no se pudo verificar el método de la caja de culling; la hitbox más alta lo reduce). Sonidos de fauna: ver abajo.
- **Sonidos de fauna**: no se encontró ningún fallo estático (44 eventos, 94 .ogg mono vorbis 32 kHz, sin archivos faltantes, volumen -12 dB medio, registro igual que MabeastSounds, sounds.json válido). Para ubicar la causa en el juego: `/playsound mzcheckpoint:fauna.forest_deer.ambient master @s`; si suena, el fallo está en cuándo se llama (el sonido ambiente vanilla es poco frecuente, ~1 vez cada varios segundos); si no suena, revisar `latest.log` por "Unable to play unknown soundEvent" o por errores de lectura del .ogg.
## Satella: modelo del mod del amigo (28-12-2026)
- A pedido del usuario se descarta la Satella propia (cubos/voxel) y se usa el modelo y la textura de la Satella de "Hah! Ueuh~" (NoiiLive). Ver CREDITOS_MOD_AMIGO.md (licencia All Rights Reserved: falta permiso para distribuir).
- `SatellaLayout.java` (generado por `tools/mod_amigo/generar_satella_layout.py`) ahora guarda partes con varias cajas, pose con rotacion, inflado y espejo; `SatellaModel.java` reescrito para ese formato; `satella.png` (128x128) y `satella_glow.png` (solo las joyas del pecho) reemplazados. El renderizador no cambia salvo un comentario.
- Animacion: cabeza sigue la mirada; brazos con la formula del mod original (completa al cruzar, leve sway en reposo); flotacion lenta.
- NO compilado ni probado en Minecraft (sin Gradle por pedido; el layout si se compilo suelto con javac). `tools/exportar_bbmodel.py` y `tools/generar_satella.py` quedan obsoletos para este modelo.
- Extraccion de Rem, Ram, Emilia, Reinhard, Subaru, armaduras, sonidos e items a `extraido_mod_amigo/` (sin registrar como entidades/items).
- Respaldo previo en /home/claude/respaldo_satella_20261227_2155. Trabajo sin commit ni push.

## NPC: Rem, Ram, Emilia y Reinhard (28-12-2026)
- Entidades `mzcheckpoint:rem`, `:ram`, `:emilia`, `:reinhard` (una sola clase `npc/CharacterNpc`, registro en `npc/NpcEntities`). **No aparecen solas**: no hay reglas de spawn ni huevo, solo `/summon mzcheckpoint:rem` (etc.). Quedan quietas, miran a los jugadores, son invulnerables, silenciosas y no desaparecen. Sin dialogo todavia.
- Cliente (`client/npc`): `NpcLayouts` (generado por `tools/mod_amigo/generar_npc_layouts.py`), `NpcModel`, `NpcRenderer` (escalas del mod original: Rem/Ram 0,85, Emilia 0,9, Reinhard 1,0), `NpcClient`. Texturas `entity/npc_<nombre>.png`.
- Animacion: la del mod original (cabeza sigue la mirada, brazos y piernas oscilan al caminar). Nombres agregados a `en_us.json` y `es_es.json`; entrypoints agregados a `fabric.mod.json` (solo adiciones).
- Sin compilar ni probar en Minecraft; las APIs usadas son las mismas que en MabeastModel/CultModel/EchidnaRenderer.
- Se eliminaron de `extraido_mod_amigo/` los sonidos `hahh` y `ueuh` (pedido del usuario).

## Armaduras de Rem/Ram, Emilia y Reinhard (portadas de "Hah! Ueuh~")
- Ítems nuevos (pestaña Combate): `maid_headband/dress/leggings/shoes` (doncella, la usan Rem y Ram), `emilia_rose/top/boots`, `reinhard_coat/pants/shoes`. Subaru no se toca (ya existe `subaru_tracksuit`).
- Son armaduras normales (se equipan, protegen, se desgastan). Valores de protección PROPIOS, no los del mod original (no se pudieron recuperar): doncella y Emilia tipo hierro, Reinhard tipo diamante.
- Capa vanilla invisible (`equipment/outfit_invisible.json`); el modelo 3D original se dibuja con `client/outfit/OutfitLayer` sobre cualquier humanoide. Archivos nuevos: `outfit/OutfitItems`, `client/outfit/{OutfitModel,OutfitLayer,OutfitClient,OutfitLayouts}`, generador `tools/mod_amigo/generar_outfits.py`.
- Aditivo en `fabric.mod.json` (2 entrypoints) y en tags `head/chest/leg/foot_armor`.
- SIN VERIFICAR en el juego (ni compilación hasta correr `compile-check`). APIs de render supuestas: `LivingEntityFeatureRendererRegistrationCallback`, `RenderTypes.entityCutoutNoCull`, campos `*Equipment` del estado.

## Petelgeuse: rediseño en tres fases (28-12-2026, sin compilar ni probar en el juego)
- Arreglado: las patas de la araña se veían como cajas violetas (el renderizador no descartaba caras traseras).
- Tres fases en lugar de cuatro, ritmo más lento, ventanas de contraataque y remate propio por fase.
- La araña ya no usa manos voladoras: ataca con sus patas; animaciones nuevas.
- Escombros temporales, piedras que caen, Dedos, música por fase y carteles (`Stage.java`).
- Cinemática nueva de posesión, final más largo y jugadores ocultos durante las cinemáticas.
- Derrumbe con huecos nuevos (se restaura al reiniciar), parpadeo de luces, rocas arrojadas, araña en paredes y manos desde las paredes en la fase III.

## Od Lagna y almas, primera base (28-12-2026) — sin compilar ni probar
- Paquete nuevo `soul/`: naturaleza de cada alma por tipo de entidad, perfil persistente por jugador (marcas de regresos, residuo de Factor, observaciones), registro de Od Lagna por mundo (`mzcheckpoint/soul/od_lagna.txt`) y `SoulService` como única puerta para otros sistemas (`natureOf`, `isExceptional`, `reading`, `disturb`, `observe`).
- Protagonista: el primer jugador que entra al mundo (`/zeroalma protagonista` lo cambia). Ningún texto revela su identidad.
- Return by Death no se modificó: el residuo se registra en `Rewind.PLAYER_STATE` (retrocede con el punto de control), las marcas del alma no, y lo que Od Lagna recibió después del punto de control se deshace.
- Factor de Bruja: el Campeón del Culto perturba el alma; no se transfiere ni se absorbe.
- Echidna: tema nuevo «¿Qué ves en mi alma?» (texto y subtítulos, sin voz). Enciclopedia: 5 fichas que se desbloquean por observación. Leer un documento del Culto cuenta como observación.
- No hay sistema de magia, maná ni Autoridades (se eliminó antes): la Puerta solo se describe.

## Od Lagna y almas, expansión (28-12-2026) — sin compilar ni probar
- Naturalezas, estados, alteraciones que se disipan y marcas permanentes que cambian lo que se percibe.
- Fuentes de alteración: Campeón del Culto, maldición (ahora solo se nota al activarse, salvo que ya hayas cortado una), Evangelio en la mano, colgante y cristal (calman), Santuario, sitios del Culto, bruma, Jardín, tumba de un ciclo anterior, miradas del Culto.
- Od Lagna registra partidas, liberación de Factores (borrosa), caída de la Ballena y ataduras rotas, con lugar; muestra rastros. No anota al protagonista.
- Echidna: investigación por etapas (una por té y con datos nuevos) y una decisión del jugador.
- 7 fichas nuevas en la Enciclopedia. Detalle y pendientes en `OD_LAGNA.md`.
- `CurseService.isCurseActive` es el único cambio en `mabeast/`.

## Od Lagna: Cuña, Gran Árbol, niebla, Satella y personajes (28-12-2026) — sin compilar ni probar
- Anomalías distintas y por etapas para la Cuña de Resonancia y el Gran Árbol.
- La niebla de la Ballena distorsiona registros de Od Lagna sin borrarlos; Return by Death también deshace esas distorsiones.
- Reacciones sutiles de Satella, sin palabras ni revelaciones.
- Reacciones de Puck, Beatrice, Emilia, Rem, Ram y Reinhard; ellos las olvidan al volver atrás.
- Petelgeuse cuenta como portador de Factor. 5 fichas nuevas. Return by Death no cambió. Detalle en `OD_LAGNA.md`.

## Sistema de exploración, estructuras y mazmorras (sin compilar ni probar)
- Código nuevo en `explore/`: `SiteDef`, `SiteBuilder`, `ExploreWorld`, `ExploreState`, `ExploreService`, `ExploreListener`. Datos en `data/mzcheckpoint/explore/` (índice y 5 sitios originales: refugio de cartógrafos, casa de postas, taller del herbolario, capilla del manantial, mansión Alder).
- Reutilizado: enciclopedia (+8 entradas de historia, aditivo), `BlockJournal`, `Rewind.PLAYER_STATE`, `MapZones`, `ValdoriaSite`, `CaveSite`, `StructureService`. `fabric.mod.json`: un entrypoint añadido.
- Herramientas: `tools/exploracion/planos.py` (planos desde arriba en `docs/exploracion/planos/`) y los generadores de datos de ejemplo.
- Documentación completa en `EXPLORACION.md`. NO implementado: criaturas por sitio, cinemáticas, generación automática, misiones. SIN VERIFICAR: compilación y todo el comportamiento en el juego.

### Exploración: criaturas y cinemáticas cortas (sin compilar)
- `creatures` en los sitios (con motivo obligatorio): rata de alas negras en el túnel del refugio y wagpig asilvestrado en el establo de la casa de postas. Reaparecen tras Return by Death; no se duplican.
- Efecto `cinematic`: `ExploreCinePayload` + `client/explore/ExploreCineClient` reutilizan `DirectorClient.play` (motor sin cambios). Usado en la capilla y la mansión Alder. `fabric.mod.json`: un entrypoint de cliente añadido.

## Daño localizado — implementación (rama feature/dano-localizado-implementacion)
- Nuevo paquete puro `com.mzcheckpoint.body` (8 partes, balance validado, ventana crítica, pérdida, sangrado, tratamientos, bolsa con política A11, registro de suspensión en disco, clasificación COMPLETA/DEGRADADA/FALLIDA, jugadores simulados) con pruebas `tools/com/mzcheckpoint/body/*Sim.java` y `PlayerStateRegistrySim`.
- `PlayerStateRegistry`: métodos aditivos (`captureReporting`, `restoreReporting`, `restoreOnly`); los existentes no cambian.
- Conexión con Minecraft (SIN compilar ni probar; CI pendiente): `body/mc/BodyService`, `body/mc/McItemCodec`, ganchos en `ZeroCheckpoint` (puerta de guardado, `SafePoint` con cuerpo, registro y verificación en `sendRestoreDone`, jugadores simulados fuera del conteo), entrada en `fabric.mod.json`, claves de idioma.
- Detalle, límites y lo no hecho: `DANO_LOCALIZADO_IMPLEMENTACION.md`.
- Segunda pasada: brazo principal por `getMainArm`, daño desde `AFTER_DAMAGE`, tope de salud vainilla por cuerpo, gateo (PlayerPoseMixin), cojera, partículas de sangrado, objetos de tratamiento (`BodyItems` + texturas/modelos/recetas/idioma). Sin compilar ni probar.
- Tercera pasada: representación visual (sincronización `BodySyncPayload`, `BodyVisualClient`, mixins `BodyRenderStateMixin`, `BodyExtractMixin`, `BodyModelMixin`, `BodyFirstPersonMixin`). Sin compilar ni probar.

## Cinemáticas de muerte y pérdida de miembros (sin compilar ni probar) — 2026-12-28
- Muerte: `DeathScene`, `DeathContext`, `DeathPosePayload`, fase `SCENE` en `ReviveCinematic`, `RbdPayload` con categoría; `DirectorClient.play(..., surviveDeath, hurtGraceS)`.
- Miembro desprendido: `DetachedLimb`, `LimbEntities`, `LimbLossPayload`, `LimbClient/LimbRenderer/LimbModel/LimbLossScene`; marcha y equipo en `BodyModelMixin`.
- Detalle y pendientes: `DANO_LOCALIZADO_IMPLEMENTACION.md` §8.

## Segunda revisión estática del daño localizado y las cinemáticas de muerte (sin compilar ni probar) — 2026-12-29
- Errores corregidos: salto de escena, pantalla de muerte, mixins (sin `@Shadow`, descriptores explícitos), mangas/pantalones, objeto de mano, fugas del cliente.
- Nuevo: reacción al perder un miembro, armadura en el miembro desprendido, sonidos propios (`tools/generar_sonidos_muerte.py`).
- Informe y riesgos: `DANO_LOCALIZADO_REVISION_2.md`. Sin commit (pedido del usuario).

## Tercera revisión (sin compilar ni probar) — 2026-12-29
- Implementación: la Ballena cuenta como jefe por participación (`DeathContext`), una escena por muerte, `MixinProbe` + `/cuerpodiag`, brazos delgados y escala en el miembro desprendido, reacción con inclinación, fundido de salida, sonidos nivelados.
- Revisión estática: firmas de 1.21.11 confirmadas con fuentes públicas (NeoForge, Fabric API) donde fue posible.
- Verificación pendiente y lo no integrado (Lobo, Petelgeuse, arcos, maldición): `DANO_LOCALIZADO_REVISION_2.md`.

## Cuarta etapa (sin compilar ni probar) — 2026-12-29
- `DeathContext`: jefes por id y por proximidad (Petelgeuse y manos, integrado contra `main`), marca de maldición de Mabeast (`CurseService.drain`, una línea), ámbitos narrativos preparados (`enterScope/leaveScope`, sin usos). Detalle y tabla de fuentes: `DANO_LOCALIZADO_REVISION_2.md` (cuarta etapa).

### Pendientes del carruaje y textura del dragón (sin compilar, sin probar en el juego)
- **Recorte en cámara**: `CarriageRenderer` sobrescribe `getBoundingBoxForCulling(T)` (protected, devuelve `AABB`; firma comprobada en mappings.dev 1.21.11) con la hitbox inflada 3 bloques.
- **Enganche**: ahora es una varilla rígida de 5 bloques entre centros, resuelta cada tick con colisiones (tira y también retrocede si el dragón se acerca). Sigue siendo una regla entre dos entidades, no una unión física.
- **Asientos**: la altura de asiento es la superficie del cojín; el jugador tiene su punto de anclaje de vehículo a la cadera, así que va sentado sobre el cojín. Sin ajustar en el juego.
- **Textura del dragón**: escamas superpuestas escalonadas con brillo frío en el borde superior, placas ventrales, cola/patas con escama fina, plumas crema en la cresta y la punta de la cola (la pluma ahora se extiende hacia atrás en lugar de un bloque vertical). Verificado solo con `tools/art/` + un render propio que sigue el horneado de GeckoLib (orden de vértices y UV por cara).

## 2026-12-30 — Sistema del cuerpo reemplazado por el de First Aid (sin compilar ni probar, sin commit)
Ver `CUERPO_FIRSTAID.md`: vida por parte y reparto del daño de First Aid, vendaje y curita, HUD abajo a la derecha (`/cuerpohud`), eliminación de sangre/sangrado/ventana/torniquete/sutura/kits, textos es_es/en_us, y correcciones visuales (skin del dueño en miembros sueltos, parpadeo de miembros, pose de arrastre en cliente). El mod pasará a GPL-3.0-or-later al distribuirse.
- **Textura del dragón, 2.ª pasada** (se veía de piedra): plumaje de plumas redondeadas escalonadas de 3 × 2 px, con punta clara y sombra bajo la pluma superpuesta, variación cálida/fría por pluma y sin el ruido de grano; tono base pardo-carbón. Muslos "emplumados", gorguera crema en el pecho y manto sobre el lomo. Revisado solo con el render propio (`d3d`), no en el juego.
- **Dragón, 3.ª pasada**: quitado el "gorro" de cuero (quedan solo las correas de mejilla y las argollas), gorguera en el cuello, plumas colgando de los brazos y de la cola, pecho y grupa más anchos. Mismos huesos que antes (animaciones sin cambios). Solo verificado con el render propio.
- **Corrección importante de texturas (todas las especies y el carruaje)**: GeckoLib calcula las caras de cada cubo con el tamaño REDONDEADO HACIA ABAJO (`BakedModelFactory#buildQuad`, `Math.floor`), pero el generador pintaba y colocaba las regiones con el tamaño real. En cubos con medidas .5 (correas, plumas, bandas) varias caras caían en zonas sin pintar, es decir transparentes: el "trozo flotando" de la cabeza del dragón. Antes quedaban sin pintar 109 de 576 caras del dragón, 51 de 468 del carruaje y 25 de 150 del ciervo. `tools/art/gen_fauna_models.py` ahora coloca y pinta con los tamaños redondeados (mínimo un texel para caras de ancho 0) y una comprobación sobre las 1.572 caras de los 7 modelos da 0 incompletas. Cambia el atlas de todos los modelos (las animaciones no cambian). Verificado leyendo el archivo de textura, no en el juego.

## Serah: pecho como el de Elsa (30-dic-2026): SIN COMPILAR NI PROBAR
- Hueso nuevo `bust` (hijo de `chest`) en `serah()` de `tools/npc/generar_npcs.py`: misma caja que `x_chest` de Elsa en `tools/npc/skins_3d.py` (8 × 5 × 3, engrosada 0,35, filas 2 a 7 del torso), cubierto por la coraza con la franja del tabardo. Sigue la respiración del torso.
- A diferencia de Elsa, la caja no va inclinada 22,5°: no pude verificar el signo de la rotación en el formato de los vecinos. Si se quiere la inclinación, se prueba en el juego.
- Regenerados `npc/serah.geo.json` y `textures/entity/npc/serah.png` (el atlas se reordena, por eso el diff del geo es grande). Revisado solo con `tools/npc/vista.py`.

## Elsa: pecho sin inclinar (como Serah) — SIN COMPILAR NI PROBAR
- `tools/npc/skins_3d.py`: `x_chest` de Elsa pasa de rotación (−0,3927, 0, 0) a (0, 0, 0); misma caja que el `bust` de Serah. Regenerado `SkinnedLayouts.java` (solo cambia esa rotación; la textura queda igual). Para volver atrás, restaurar −0,3927.
- No hay vista previa: `tools/npc/vista.py` solo lee `npc/*.geo.json` y Elsa es un modelo con skin. Falta verla en el juego.

## Derribo y rescate (First Aid adaptado a Return by Death)
Cabeza/torso a 0 derriba en vez de matar (modo configurable); rescate con venda, curita, inyector de adrenalina o desfibrilador (ítem nuevo); ejecución con espada/hacha; `/rendirse`. Ver `CUERPO_FIRSTAID.md`. Pruebas: `KnockdownSim`. Sin verificar en juego.
## Dragón terrestre: domesticación con zanahoria — SIN COMPILAR NI PROBAR
- Causa: `isGift` del dragón solo aceptaba bloque de heno y zanahoria dorada; la zanahoria común no hacía nada, así que nunca se vinculaba y, como la silla exige dueño (`gearInteract`), tampoco se podía montar.
- `FaunaEntity.isGift`: ahora acepta zanahoria, zanahoria dorada, bloque de heno, trigo y manzana.
- `FaunaRules.trustGain`: dragón 8 → 20 por regalo (unos 5 regalos en vez de ~13; el enfriamiento de 30 s entre regalos no cambia).
- Para vincular siguen haciendo falta: confianza 100, adulto, vida ≥ 50 %, agachado, sin espada/hacha en mano, de día sin lluvia y sin Wolgarm a 24 bloques. Luego la silla se pone con clic derecho sobre el dragón.

## Dragón acuático (`water_dragon`) — SIN COMPILAR NI PROBAR
- **Qué es:** segunda especie de la categoría Dragón, hermana del terrestre. Vive en orillas de ríos, lagos y pantanos (`Species.WATER_DRAGON`, hábitat `WATER_EDGE|SWAMP|FOREST|PLAINS` y además agua a ≤ 4 bloques, ver `FaunaService.fit`), de día, solitario/territorial. Vida 60, daño 8, velocidad 0,22. Mismo tamaño de caja (1,4×2,2) que el terrestre.
- **Domesticación:** salmón crudo (`Items.SALMON`). Mismas reglas que el terrestre (confianza 100, agachado, de día sin lluvia, sin arma en mano; 20 de confianza por regalo). Silla de dragón y montura con las mismas reglas (`Species.isDragon()` reemplaza a las comprobaciones `== LAND_DRAGON` en `FaunaEntity`, `FaunaRules`, `FaunaService`, `FaunaSounds`, `FaunaClient`).
- **Agua:** respira bajo el agua (`canBreatheUnderwater`); montado y dentro del agua nada hacia donde mira el jinete (la componente vertical de `getRiddenInput` sale del cabeceo) y el jinete recibe Respiración acuática (80 ticks, renovada cada segundo). Animación `swim` (se elige cuando `isInWater()`). El `Roam` ya no descarta destinos con agua para esta especie.
- **Modelo y textura:** `tools/art/gen_fauna_models.py` (`M["water_dragon"]`): mismo esqueleto y proporciones que el terrestre (la silla, el asiento y las animaciones valen para los dos), pero con aletas (dorsal, nuca, mejillas, cola vertical), pies de remo y escamas de pez. Se regeneraron solo los archivos nuevos (las demás especies salen idénticas). Vista previa con el renderizador de prueba: sin cuadros sueltos ni caras vacías a la vista; no se vio en el juego.
- **Sonidos:** `tools/art/gen_fauna_sounds.py water_dragon` (sin argumentos regenera todo; con nombre de especie solo esa). Voz del terrestre una quinta más aguda, con capa de burbujeo, y chapoteo como paso. Se corrigió además que el script borraba las entradas de `sounds.json` posteriores al bloque `fauna.*` (p. ej. `body.heartbeat`) y que lo reescribía en otro formato.
- **Texto:** nombre y subtítulos es/en, ficha del bestiario, entrada en el catálogo de la enciclopedia. La ficha del terrestre ahora menciona zanahorias, trigo y manzanas.
- **Sin verificar (no hay jars de Minecraft aquí):** nombre `canBreatheUnderwater` (Yarn: `canBreatheInWater`); que el viaje en agua de `LivingEntity` use la componente Y de `getRiddenInput`; la navegación terrestre por agua: el dragón salvaje flota y camina por la orilla, no bucea por sí solo (solo montado nada libremente); la postura del jinete al nadar; aparición natural en las orillas; proporciones y aleta de cola del modelo; el sonido.
- **Probar en el juego:** `/summon mzcheckpoint:water_dragon`, darle salmón (varias veces, agachado, de día), ponerle la silla, montarlo y entrar al agua; mirar arriba/abajo; que el jinete no se ahogue; animación de nado; `/playsound mzcheckpoint:fauna.water_dragon.ambient master @s`.

## Dragones pasivos de ciudad: Lugunica (terrestres, algunos con guardia) y Priestella (acuáticos) — SIN COMPILAR NI PROBAR
- **Pasivo** (`FaunaEntity.passive`, guardado en NBT `Passive` y en el estado de Return by Death): `setTarget` lo ignora, así que no ataca, no defiende ni ataca al ser golpeado; el aviso territorial (`Territory`) tampoco corre. Sigue siendo domesticable. No se limpia por exceso de población (`cull`) y su silla no se suelta al morir (para no regalar sillas).
- **`fauna/AmbientDragons`** (se llama desde el servicio de fauna, un jugador por periodo, solo con jugador a menos de 96 bloques):
  - **Lugunica:** hasta 3 dragones terrestres pasivos a ≤ 48 bloques de la entrada sur de la capital; hasta 2 llevan silla y un `royal_guard` montado. La posición es la **llegada de `/rezero tp lugunica`** (`CapitalArc.ARRIVAL` = 379, 915 dentro de «royal_capital», único punto medido del repositorio; mi suposición es que es la entrada sur, según el mensaje del Arco 2). Otras entradas o caminos: añadir una línea a `LUGUNICA_POSTS` con coordenadas medidas. No se inventó ninguna.
  - **Priestella:** hasta 2 dragones acuáticos pasivos a ≤ 80 bloques del jugador, solo sobre agua real (≥ 2 bloques de profundidad) dentro de `LAKE_RADIUS` del centro (`PriestellaSite.origin`). Si Priestella no está en el mundo no hace nada.
  - Los guardias sin dragón (Return by Death vuelve a crear los mobs sin pasajeros, o murió el dragón) suben a otro dragón libre cercano o desaparecen a los 30 s.
- **Guardia Real** (`royal_guard`): nuevo `CharacterNpc` (invulnerable, quieto, sin comportamiento de historia), skin 64×64 dibujada desde cero (`tools/npc/skin_guardia_real.py`; casco y coraza de acero, sobretodo azul), nombre es/en y cuatro frases al hablarle. Usa el modelo estándar de skin; no hay modelo 3D propio.
- **Sin verificar:** `Entity#addTag/getTags`, `Mob#setTarget` como override, `startRiding` de un NPC sobre un dragón ensillado (asiento y postura), que el dragón con guardia pasee con el pasajero, el aspecto de la skin en el juego, que el punto elegido sea de verdad la entrada y que Priestella tenga agua suficiente en el sitio. Los dragones no aparecen de forma retroactiva en chunks ya generados sin un jugador cerca (se crean al acercarse).
- **Probar:** `/rezero tp lugunica`, caminar a la entrada y esperar unos segundos; `/rezero tp` hacia Priestella (o recorrer su lago) y buscar dragones acuáticos; pegarles (no deben reaccionar); hablarle al guardia; Return by Death con un guardia montado.

## NPC sentados al montar (guardias sobre dragones) — SIN COMPILAR NI PROBAR
- `NpcRenderer.State.riding` (propio, rellenado en `extractRenderState` con `Entity#isPassenger`, mismo patrón que `LeviathanRenderer`) y `NpcModel.setupAnim`: montado, piernas hacia delante y algo abiertas (xRot −1,4; yRot ±0,31; zRot ±0,08) y brazos al frente (−0,63). Vale para todos los NPC de personaje. La altura exacta de la cadera sobre la silla y que las piernas no atraviesen el lomo no se pueden comprobar sin el juego.

## Dragones Diana (cuadrúpedos, canon) — SIN COMPILAR NI PROBAR
Parte 1 del documento de dragones del usuario (familia terrestre). El dragón terrestre bípedo emplumado se queda como está (decisión del usuario); la Diana es una especie nueva.
- **Especies:** `diana_black` (Diana negra, la de Patrasche), `diana_scarlet` (escarlata, la de Romy) y `diana_desert` (variedad desértica, gyrus). Categoría Dragón: misma silla, montura, vínculo (zanahoria/heno/trigo/manzana) y carruaje (`Species.ridesOnLand()`, antes solo `LAND_DRAGON`). Vida 80/75/70, daño 10/11/9. Hábitat natural: negra llanura/bosque/montaña, escarlata llanura/sabana, desértica desierto y mesa (nuevo bit `DESERT` en `habitatBits`). Caja 1,3 × 1,9; asiento a 1,4 bloques (`DragonGear.seatHeight`, medido en el modelo: lomo 21 px + silla).
- **Modelo propio** (`M["diana_*"]` en `tools/art/gen_fauna_models.py`; no es el bípedo con otra textura): cuerpo cuadrúpedo de 22 px, cuello robusto en S de tres huesos (`neck`, `neck2`, `head`) con cresta de crestas óseas, hocico alargado con mandíbula, volante tras la cabeza, cola de cuatro huesos con púas, patas de tres segmentos (muslo, caña, pie con garras); traseras angulosas y más musculosas. Hueso `saddle` oculto si no hay silla. Texturas de escamas pequeñas solapadas por raza (negra con brillo azulado, escarlata, arena). Ojos ámbar.
- **Animaciones** (8): caminar en diagonal, correr (galope), reposo, pastar, alerta, descansar, sentarse y atacar. Los pies se mantienen planos contrarrotando.
- **Sonidos:** voz del dragón terrestre remuestreada por raza (negra grave, escarlata aguda, desértica seca con siseo). Generados solo los nuevos (`gen_fauna_sounds.py diana_black diana_scarlet diana_desert`).
- **Lugunica:** los dragones pasivos de la entrada ahora son Diana negra (2 de cada 3) y escarlata (1 de cada 3), algunos con guardia.
- **Textos:** nombres es/en, subtítulos, fichas del bestiario y catálogo.
- **Sin verificar / pendiente:** todo en el juego (asiento a la altura de la silla, jinete sin atravesar el lomo, marcha con los pies planos, tamaño de la caja contra la cabeza que sube más); no se probó el enganche del carruaje con la Diana (cuerpo más corto que el bípedo); no hay variación de tamaño entre ejemplares ni razas de montaña, bosque, llanura, nieve y carga (solo las tres canon); acuáticos, voladores y Volcanica siguen pendientes.

## 2027-01-01 — Se descarta todo el porte de First Aid (original y Enhanced)
- Por pedido del dueño se revirtieron los commits del porte (First Aid original y First Aid Enhanced: cuerpo por partes nuevo, HUD, medicinas, derribo, pantalla del cuerpo, náuseas, trauma, plantas) y se volvió al sistema de daño localizado anterior (`4f13a24^`). Las entradas de CAMBIOS sobre ese porte quedan arriba solo como historia; ya no describen el código.
- Se quitaron también sus textos de idioma, sonidos `body.*` y documentos (`CUERPO_FIRSTAID.md`, `PORTE_FIRSTAID_ENHANCED.md`, `LICENSE_FIRSTAID_ENHANCED.md`). El mod ya no incluye código de First Aid, así que la nota de GPL no aplica.
- Sin compilar ni probar en el juego. Quedan en el historial de git los commits originales por si se quiere recuperar algo.

## 2027-01-01 — Se descarta todo el daño localizado
- Por pedido del dueño se quitó el sistema de daño localizado completo: partes del cuerpo, pérdida de miembros, vendas, torniquete, sutura y bolsa de sangre, HUD, miembros sueltos, mixins del cuerpo, puntos de regreso con estado corporal y las cinemáticas de muerte nuevas (`DeathScene`, `DeathContext`, sonidos `cine.death_*` y `limb_loss`), junto con sus textos, recetas, pruebas puras y documentos.
- Return by Death, checkpoints y las escenas de otras sesiones (huidas con QTE, `SceneShield`) se conservan; `DirectorClient` mantiene sus opciones de escena porque las usan las huidas.
- Sin compilar ni probar en el juego. Los commits anteriores siguen en el historial de git.

## Etapa 1 del porte de First Aid Enhanced: náuseas y vómitos
Clases puras adaptadas de Enhanced en `body/enh` (`NauseaRules`, `NauseaState`, `VomitingState`), `BodyNausea` (servidor: el efecto Náusea y la abstinencia de morfina generan náusea; hay vómitos con pérdida de hambre, partículas, sonido y frenado de movimiento). Prueba `NauseaSim` (19). Sin compilar en CI ni probar en juego. Plan: `PORTE_FIRSTAID_ENHANCED.md`.

## Bestiario lote 3: 14 especies propias registradas — SIN COMPILAR NI PROBAR
Especies originales del mod (no canon): `horned_wolf`, `thorn_deer`, `frost_fox`, `swamp_toad`, `borer_mole`, `river_biter`, `lake_turtle`, `plains_runner`, `cliff_stalker`, `ruin_lizard`, `root_beetle`, `cave_spider`, `ember_salamander`, `ash_crow`.
- Registro, atributos, IA por temperamento, sonidos sintetizados, botín, fichas del bestiario y textos es/en. Objetos nuevos: `ember_gland` (3 cargas ígneas con carbón) y `root_carapace` (escudo con 6 tablas).
- `river_biter` y `lake_turtle` aparecen en el agua. Sin bioma de ruinas: el lagarto sale en jungla y mesa. Sin bioma volcánico en el mundo normal: la salamandra sale en los deltas de basalto del Nether.
- El topo excava solo de forma visual: no pone ni rompe bloques.
- Probar: `/summon mzcheckpoint:<id>`.

## Mabestias en el estilo aprobado, tanda 2 — SIN PROBAR EN EL JUEGO
`courtesan_bear`, `thorn_deer`, `frost_fox` y `plains_runner` rehechos (`tools/art/beast_alex.py`), con los mismos huesos para conservar las animaciones. Revisados solo con la vista previa de `tools/art/preview_beasts.py`.

## Mabestias en el estilo aprobado, tanda 3 — SIN PROBAR EN EL JUEGO
`horned_mouse`, `possum`, `benescy`, `swamp_toad` y `borer_mole` rehechos con los mismos huesos; las grietas del Benescy brillan (glowmask). Revisados solo con la vista previa.

## Mabestias en el estilo aprobado, tanda 4 — SIN PROBAR EN EL JUEGO
`abonsconda`, `misfortune_bird`, `river_biter`, `lake_turtle` y `cliff_stalker` rehechos con los mismos huesos. Revisados solo con la vista previa.

## Mabestias en el estilo aprobado, tanda 5 — SIN PROBAR EN EL JUEGO
`ruin_lizard`, `ember_salamander`, `root_beetle`, `cave_spider` y `ash_crow` rehechos con los mismos huesos. Las grietas y la llama de la salamandra brillan. Con esto las 23 mabestias GeckoLib usan el estilo aprobado. Revisadas solo con la vista previa.

## Rediseño de HUD e interfaces (SIN COMPILAR NI PROBAR)
Diseño aprobado por el dueño (maqueta "vidrio violeta"). `ZeroUi`: paneles de vidrio con esquinas cortadas, brillo dorado y rombo, fondo nocturno con estrellas, barras con brillo y marcas, botones con resalte dorado, iconos de pixeles (`icon`), `chip` y `heading`. Como todas las pantallas RPG usan `ZeroUi`, se restilizan juntas. HUD del jugador rediseñado (rango, vida, resistencia, combo en rombos, efectos activos), barras de jefe, avisos y pantalla de muerte. Sin cambios de lógica.

## Bestiario de Augria: gusano de arena, topo emplumado y Rey Caballo Hambriento — SIN COMPILAR NI PROBAR
Aspecto según el canon (Sunamimizu, Hanemogura, Gabaō); números, tácticas y apariciones son del mod.
- `sandworm`: sin ojos; un jugador agachado solo es detectado muy cerca. Avanza invisible bajo la arena, se detiene, marca un círculo de arena (~1,3 s) y emerge golpeando a quien siga dentro. No pone ni rompe bloques.
- `feathered_mole`: excava igual que el topo perforador; si recibe 20 de daño de frente, se le rompe el cuerno y muere.
- `hungry_horse_king`: 5,6 bloques de alto, inmune al fuego, sus golpes prenden fuego, se regenera si no está en llamas y detecta como el gusano.
- Aparecen solo en desiertos (el rey, muy raro). Botín con objetos ya existentes. Fichas, textos y sonidos sintetizados.
- Probar: `/summon mzcheckpoint:sandworm`, `feathered_mole`, `hungry_horse_king`.

## Rey Caballo, gusano de arena y Oso cortesano rehechos a pedido del usuario — SIN COMPILAR NI PROBAR
- `hungry_horse_king`: según la imagen de referencia del usuario (violeta oscuro con franjas, torso alto, cuerno largo en espiral, brazos con garras y luces naranjas, llamas pequeñas alrededor).
- `sandworm`: escala ×2,8 (unos 10 bloques, caja 3,4 × 9,5), 180 de vida, 14 de daño, círculo de aviso de 4,5 bloques.
- `courtesan_bear`: erguido en dos patas, ~2,9 bloques, verde musgo, 70 de vida, 9 de daño, animaciones propias.

## Criaturas excepcionales: Gran Conejo, Escorpión Carmesí, Ciempiés Ataúd y Serpiente Negra — SIN COMPILAR NI PROBAR
Ninguna aparece sola en el mundo (solo `/summon`, hasta que la campaña las use).
- `great_rabbit`: enjambre de conejos con cuerno; atacan personas y animales y se dividen mientras tienen presa, máximo 24 en 48 bloques.
- `crimson_scorpion`: aspecto según la referencia del usuario; aguja de luz a distancia con línea de aviso, veneno.
- `coffin_centipede`: carga el ataúd; solo se defiende. Todavía no se puede montar ni sigue una ruta.
- `black_serpent`: invisible e invulnerable (salvo `/kill`); deja sombra, envenena y marea a quien se acerque y se va a los 3 minutos. No cambia bloques.
- Sin verificar: comportamiento con Return by Death de los conejos creados durante el combate.

- WORLD-01 (2-ene): Capital–Mathers contiguas con Lifaus de transición, postas con carruaje (`/posta`), Umbral (acceso propio al End), sin apariciones vainilla, expansiones de atlas. Sin compilar ni probar. Ver `docs/world-01/WORLD-01-ESCALA-ESTRUCTURAS.md`.

## Wolgarm, Wagpig y rata alada negra: más pelaje — SIN COMPILAR, PROBAR NI PREVISUALIZAR
Planos dentados de crines, cerdas y mechones añadidos a sus modelos (`tools/art/gen_mabeast_models.py` regenera `MabeastLayout.java`, texturas y ojos). Comportamiento sin cambios.

## Encargos de caza y Return by Death — SIN COMPILAR NI PROBAR
- Dos encargos opcionales en `npc/Errands.java`: Ram pide 2 colmillos de Guiltylowe (etapas 45-69) y Beatrice 3 flores de Oiranguma (61-69). Se ofrecen cuando se completa su primer encargo. No cambian la historia principal.
- `Beast` ahora restaura también el daño al cuerno del topo emplumado al volver con Return by Death. Según `Rewind`, las mabestias creadas después del checkpoint (como los conejos nuevos) se eliminan y las muertas vuelven.

- WORLD-01 (2-ene): `lugunica_v2` con las medidas reales (Augria, lagos) y Lifaus anclado al Árbol de Flugel. v1 intacto. Sin compilar ni probar.

## Dragón terrestre: plumas en vez de bloques (SIN COMPILAR NI PROBAR EN EL JUEGO)
- `tools/art/gen_fauna_models.py`: cresta, melena, penacho de la cola, flecos, pecho, cuello, brazos y muslos de `land_dragon` pasan a plumas planas en capas (silueta dentada y degradado). Mismos huesos y animaciones.
- Regenerados `land_dragon.geo.json` y `land_dragon.png`. El dragón de agua y las Diana no cambian.
- `tools/art/preview_beasts.py`: también dibuja modelos con UV de caja.
- Vista previa por software; falta verlo en Minecraft.

## Dragones: nuevo dragón terrestre y piel lisa en todos (SIN COMPILAR NI PROBAR EN EL JUEGO)
- `land_dragon` rehecho según la referencia del usuario (reemplaza las plumas de la entrada anterior): gris carbón, panza color arena, pecho hondo y cintura fina, cola levantada con bandas de cuero, penachos compactos (cabeza, grupa y cola), casco y riendas. Mismos huesos, animaciones y montura.
- Dragón de agua y Diana: la piel y las aletas ya no tienen patrón de escamas/cuadrícula. Su forma no cambia.
- Vista previa por software; falta verlo en Minecraft.

## Dragones en el estilo de las mabestias (SIN COMPILAR NI PROBAR EN EL JUEGO)
- Nuevo `tools/art/beast_dragons.py`: terrestre, de agua y las tres Diana con cajas en ángulo, planos dentados y pixel art como el bestiario. Reemplaza la forma y textura de las entradas anteriores.
- Conservan huesos, pivotes, rotaciones de reposo, animaciones y montura. Orden: `gen_fauna_models.py` y luego `beast_dragons.py`.
- `beast_alex.py`: nuevo borde `^f` (pluma en hoja). `gen_fauna_models.py` ya no escribe geo/textura de dragones.
