# Priestella — Documento de diseño v0.3 (ZeroCheckpoint)

Dec 11, 2026 · @claud

Priestella se propone como una ciudad circular de 1.600 bloques de diámetro interior, en anfiteatro de cinco niveles sobre un lago, con cuatro distritos y cuatro torres de control. Cada medida se justifica con la novela, el anime y tus capturas, y lo canon se separa de lo interpretado. Versión 0.3 para revisión: escala confirmada como objetivo de diseño, orientación decidida (puerta principal al este), prototipo representativo antes de construir la ciudad completa y sin cambios de código.

## 0. Estado del proyecto

El código del repositorio se inspeccionó el 12 de diciembre de 2026 en modo solo lectura (sección 15). Esa sección corrige y sustituye lo que las secciones 9 a 11 decían sobre el sistema técnico.

Reglas de trabajo:

- Rama `priestella` creada desde `feature/worldgen-regiones` en una copia aislada. Sin force-push y sin tocar `main`. El push lo haces tú.
- Antes de escribir nada se inspeccionan: rama y commit, sistema de regiones, posición y radio del Santuario, Garden, la Ballena Blanca y las cinemáticas, SavedData existentes, nivel del mar del mundo y dependencias.
- El informe de integración ya está hecho (sección 15).

## 1. Fuentes y método

La base es el texto original de la novela, contrastado con el anime. La wiki solo se usa donde la novela no llega, y siempre marcada.

| Nivel | Fuente | Uso |
| --- | --- | --- |
| 1 | Web novel original, cap. 5-5 «Ciudad de las Compuertas Priestella» (syosetu) y su traducción de Witch Cult Translations | Forma, perfil, distritos, puerta principal, arquitectura |
| 1 | Novela, Arco 5: caps. 28, 65 y 74 (traducciones) | Torres, Ayuntamiento, sucesos de la batalla |
| 2 | Anime temporada 3 y tus dos capturas | Aspecto, proporciones, materiales |
| 3 | Re:Zero Wiki (Fandom) | Iglesia, Compañía Muse, Torres del Tiempo, Gran Templo |
| Descartada | Respuestas de foros, wikis de rol, resúmenes generados por IA | Solo como índice para encontrar capítulos |

Descarté expresamente una respuesta de foro japonesa que habla de cinco distritos y cinco torres: contradice la novela, que da cuatro distritos y cuatro torres.

**Medición de la captura aérea.** La medí sobre el eje horizontal que pasa por el centro, porque ahí la perspectiva casi no acorta las distancias. El radio interior de la muralla mide unos 515 px. Los cuatro canales anulares aparecen a 0,21 · 0,41 · 0,62 · 0,82 del radio, con una diferencia de ±0,01 entre el lado izquierdo y el derecho. Es decir: cuatro canales casi equidistantes que dejan un centro y cuatro anillos de anchura parecida.

## 2. Rasgos que hacen reconocible a Priestella

Lo que distingue a Priestella de una ciudad medieval con canales es su forma de trampa: una ciudad circular en anfiteatro, encerrada en una muralla blanca, que desciende hacia el centro. Cada rasgo de esta tabla es obligatorio en la construcción.

| Rasgo | Referencia |
| --- | --- |
| Ciudad circular dentro de una muralla también circular, sobre un lago de agua transparente | Novela 5-5; captura 1 |
| Perfil de estadio: el borde exterior es lo más alto y el terreno baja por niveles escalonados hacia el centro | Novela 5-5 |
| Cuatro vías de agua enormes que dividen la ciudad en cuatro partes iguales | Novela 5-5 |
| Cuatro canales anulares casi equidistantes | Captura 1 (medición) |
| Canal principal doble con paseo central y farolas, y saltos de agua escalonados hacia la muralla | Captura 2 |
| Hileras densas de edificios de piedra en cada nivel, de aspecto muy occidental | Novela 5-5 |
| Edificios bajos: un edificio de cinco plantas es una rareza en ese mundo | Novela, cap. 74 |
| Muralla blanca con casetas de compuerta y cuatro grandes torres con aguja y cristal | Captura 1; novela, cap. 28 |
| Puerta principal doble: puerta exterior, río interior, puente de piedra y puerta interior | Novela 5-5 |
| Calles que rodean los canales en vez de cruzarlos en línea recta; los botes tienen prioridad | Novela 5-5 |
| Góndolas y dragones de agua | Novela 5-5; captura 2 |
| Palacios ocre con arcadas, revocos claros, tejados de teja roja, torretas cónicas, cobre verde | Captura 2 |
| Mucho arbolado entre los tejados | Captura 1 |
| Torres del Tiempo con aguja y reloj de cristal que marcan el perfil | Wiki |
| Islas de estilo Kararagi (madera, teja, jardín de grava) solo en edificios concretos | Novela 5-5 (Posada Pluma de Agua) |

**Lo que se evita:** entramado de madera, almenas por todas partes, piedra oscura, calles rectas en cuadrícula, edificios de seis o más plantas fuera de los emblemáticos y casas repetidas.

## 3. Plano general y orientación provisional

Todo el plano se expresa respecto a la **puerta principal (P)**, no respecto al norte. Los distritos se numeran en sentido horario desde P, así que girar la ciudad entera no cambia ningún otro dato. El plano que se dibuja en la conversación usa una orientación provisional, con P al este.

Estructura: un centro bajo, cuatro anillos de terraza que suben hacia la muralla, cuatro canales anulares entre ellos y cuatro vías de agua radiales que unen las cuatro puertas con el centro. Fuera quedan el lago, cuatro puentes rectos y las islas.

| Referencia | Qué sugiere | Peso |
| --- | --- | --- |
| Priestella está en el extremo oeste de Lugunica y Kararagi queda al otro lado del Tigracy | El camino desde el interior del reino llega por el este | Débil: no se dice desde qué lado llega cada viajero |
| El puente Tigracy lleva a la puerta principal | La puerta principal mira hacia el lado lugunicano | Débil |
| La torre ocupada por Sirius está en la parte norte (novela, cap. 65) | Si es la torre del 4.º distrito, y la torre de un distrito es la que abre su sector en sentido horario, P está al este; si es la que lo cierra, P está al norte | Media: depende de dos suposiciones |
| Los distritos 2.º y 3.º, los residenciales, son los más lejanos a las puertas | Coherente con cualquier orientación | Ninguna |
| La captura 1 no muestra brújula ni sol fijo | No aporta orientación | Ninguna |

Las dos orientaciones que sobreviven al análisis son **P al este** y **P al norte**. Elegí el este solo para dibujar. La decisión definitiva queda para la revisión del plano y se ata a dónde caiga Priestella en el mundo.

### Comparación de las dos alternativas

Ninguna se fija todavía. El plano comparativo está en la conversación; esta tabla recoge lo que cambia.

| Aspecto | P al este | P al norte |
| --- | --- | --- |
| Distritos 1.º, 2.º, 3.º, 4.º | SE, SO, NO, NE | NE, SE, SO, NO |
| Torres ocupadas según la novela | Este: 1.º (Lujuria) · Sur: 2.º (Gula) · Norte: Sirius | Igual |
| Torre situada en P | La del 1.º distrito | La del 4.º distrito |
| Regla torre–distrito necesaria | La torre abre el sector en sentido horario | La torre cierra el sector en sentido horario |
| Eje del puente Tigracy | Este | Norte |
| Eje de la Compañía Muse (límite 1.º/2.º) | Sur | Este |
| Distritos residenciales (2.º y 3.º) | Lado oeste | Lado sur |
| Geografía canon (Kararagi al oeste) | Encaja si el interior de Lugunica queda al este de la ciudad | Exige el interior de Lugunica al norte de la ciudad |
| Contradice el canon | No | No |

El canon no distingue entre las dos. Lo que decide es dónde caiga Priestella respecto a las demás regiones de ZeroCheckpoint, y eso solo se sabrá al inspeccionar el sistema de regiones. Dentro de cada alternativa, el plano es relativo a P y gira entero sin cambiar nada más.

## 4. Justificación de la escala

**Estado:** el radio de 800 bloques (diámetro 1.600) está confirmado como objetivo de diseño. Queda condicionado al prototipo de la sección 12. Si el prototipo no demuestra que el rendimiento, la generación y el almacenamiento son viables, se presentan alternativas con cifras y la ciudad no se reduce sin tu aprobación.

El canon no da medidas. Los 1.600 bloques de diámetro interior (radio 800) salen de cinco comprobaciones independientes que apuntan al mismo rango, no de una preferencia.

1. **Proporción de la captura.** Cada banda entre canales mide 0,2 del radio y contiene entre 6 y 8 filas de tejados. Con fondos de 12–16 bloques por edificio y calles de 4–7, una banda ocupa 130–165 bloques, lo que da un radio de 650–825. Se toma 800 dentro de ese rango.
2. **Altura de los edificios.** El Ayuntamiento, de cinco plantas, se presenta como algo raro, así que el caserío es de 2–4 plantas. Con edificios bajos la densidad de gran ciudad exige superficie, no altura.
3. **Población.** Una fuente secundaria da unos 200.000 habitantes para cada capital regional (cifra no verificada en la novela). Con 6.000 edificios salen unos 33 habitantes por edificio, plausible para casas de 3–4 plantas con varias familias. Con 1.000 bloques de diámetro serían unos 2.300 edificios y 87 por edificio, que no es creíble. Por debajo de 1.600 la ciudad deja de cuadrar.
4. **Comparación.** La Venecia histórica ocupa unos 5 km² (cifra aproximada). Priestella, con 2 km², es un 40 % de ella, razonable para una de las cinco grandes ciudades del reino.
5. **Recorrido.** Cruzar de puerta a puerta son 1.600 bloques: unos 6 minutos andando o 4 corriendo. Eso da la sensación de ciudad real sin ser tediosa.

El número de edificios (entre 5.500 y 7.000) es un resultado de las parcelas de cada anillo, no un objetivo. Si el plano final da menos, se queda en menos.

## 5. Qué representa cada anillo

La ciudad tiene cinco zonas separadas por cuatro canales anulares. Los radios siguen la medición de la captura 1; el uso de cada zona es interpretación, apoyada en lo que la novela dice de los distritos y de las puertas. Cotas con el lago en Y=62 (se ajustan al nivel del mar real del mundo). El centro queda 13 bloques por debajo del lago: si se abren las compuertas, se inunda primero, como en el canon.

| Zona | Radio (bloques) | Cota del suelo | Qué representa | Edificios típicos | Edificios (est.) |
| --- | --- | --- | --- | --- | --- |
| Centro | 0–162 | Y=49 | Corazón cívico y punto más bajo | Ayuntamiento, Consejo de los Diez, jardín circular, accesos al subsuelo | \~110 |
| Canal 1 | 162–174 | agua Y=46 | Cierra el centro | Muelles y escaleras al agua | — |
| Anillo 1 | 174–322 | Y=53 | Plazas y culto | Plaza principal con Torre del Tiempo, iglesia del Dragón Divino, parque, sedes gremiales | \~770 |
| Canal 2 | 322–334 | agua Y=50 |  |  | — |
| Anillo 2 | 334–490 | Y=57 | Vivienda densa | Casas en hilera de 3–4 plantas, patios, talleres de barrio | \~1.800 |
| Canal 3 | 490–502 | agua Y=54 |  |  | — |
| Anillo 3 | 502–650 | Y=61 | Comercio y oficios | Mercados, Compañía Muse, tiendas, almacenes de canal, tabernas | \~2.100 |
| Canal 4 | 650–662 | agua Y=58 |  |  | — |
| Anillo 4 | 662–800 | Y=65 | Anillo de las puertas | Aduanas, posadas, establos, cocheras, cuarteles, Posada Pluma de Agua | \~1.850 |
| Muralla | 800–816 | coronación Y=88 | Cierra la ciudad | Casetas de compuerta, cuatro torres de control | — |
| Muelles y lago | 816–1.500 | Y=62 (agua) | Entorno | Muelles, cuatro puentes, 8–12 islas boscosas | — |

Total intramuros: unos 6.250 edificios tras descontar las cuatro vías radiales, dentro del rango de 5.500–7.000.

**Vías de agua.** Las cuatro radiales miden 22 bloques de ancho (dos cauces de 9 y un paseo central de 4, como en la captura 2). Los canales anulares miden 12. Los canales secundarios de barrio miden 6–8. Cada cruce de una radial con un canal anular lleva un escalón de agua de 4 bloques, resuelto como cascada y esclusa: 16 en total. Las calles son sinuosas y rodean los canales, como dice la novela.

## 6. Distritos

Los distritos son los cuatro cuadrantes que dibujan las vías de agua radiales, numerados en sentido horario desde la puerta principal (en japonés, 一番街 a 四番街). La novela dice que cada uno tiene comercios y oficios distintos y que la vivienda se concentra en el 2.º y el 3.º, los más alejados de las puertas.

| Distrito | Posición respecto a P | Torre | Lo que dice el canon | Lo que se interpreta |
| --- | --- | --- | --- | --- |
| 1.º | Primer cuadrante horario, junto a P | La de P | Viajeros y alojamiento; Posada Pluma de Agua; la torre la ocupa Lujuria (Garfiel y Wilhelm); una compuerta abierta inunda parte | Aduanas, posadas, establos y comercio de paso en el anillo 4 |
| 2.º | Segundo cuadrante, lejos de las puertas | Siguiente en sentido horario | Residencial; Compañía Muse en el límite con el 1.º; la torre la ocupa Gula | Vivienda densa en el anillo 2 y comercio de barrio |
| 3.º | Tercer cuadrante, lejos de las puertas | Siguiente | Residencial; iglesia del Dragón Divino; combate contra Regulus con daños | Artesanos, talleres, plaza de la iglesia |
| 4.º | Cuarto cuadrante, junto a P por el otro lado | Siguiente | La novela no lo describe | Astilleros de góndolas, barqueros y casas acomodadas; parque con fuente |

La asignación torre–distrito es una interpretación: las torres están en las puertas, es decir, en los límites entre distritos, y se asigna a cada distrito la que abre su sector en sentido horario. Las tres torres que la novela vincula con un archiobispo (Lujuria en el 1.º, Gula en el 2.º, Sirius en el norte) encajan con esa regla cuando P está al este. Que Regulus ocupara la del 3.º no está verificado.

### Identidad arquitectónica por distrito

Todos comparten el lenguaje veneciano de la sección 8. Cada distrito lo diferencia por paleta dominante, tipo de edificio y carácter de calles y canales. El canon solo respalda la función general de cada uno; los rasgos concretos son interpretación.

| Distrito | Paleta dominante | Edificios y calles | Canales y espacios |
| --- | --- | --- | --- |
| 1.º | Cuarzo, calcita y ocre | Palacios ocre con arcadas, posadas, cocheras y aduanas; calles anchas para carruajes; acentos Kararagi en edificios concretos | Muelles amplios, plazas de llegada, banderolas |
| 2.º | Ladrillo y terracota roja | Casas-almacén estrechas de 4 plantas con poleas sobre el canal, mercados, la masa de piedra de la Compañía Muse | Puentes muy transitados, muelles de carga |
| 3.º | Rosa, blanco y cobre verde | Viviendas bajas con patios ajardinados, callejones estrechos, tendederos, iglesia con gran plaza | Canales tranquilos, mucho arbolado |
| 4.º | Crema, amarillo y pizarra azulada | Astilleros de góndolas, cordelerías, talleres, casas de barqueros, parque con fuente | Dársenas, varaderos, escaleras al agua |

La tabla anterior supone que la torre de P es la del 1.º distrito. Si se elige P al norte, la torre de P pasa a ser la del 4.º y la del 1.º queda en el límite con el 2.º.

## 7. Edificios y lugares del arco 5

Posiciones relativas a P. «Existencia» significa que el canon confirma el lugar; la posición exacta casi siempre es interpretada.

| Lugar | Qué dice el canon | Ubicación propuesta | Estado |
| --- | --- | --- | --- |
| Puente Tigracy | Gran puente de piedra hasta las puertas principales | Eje de P, \~650 bloques sobre el lago | Existencia; longitud interpretada |
| Complejo de la puerta principal | Puerta exterior, río entre la muralla y la ciudad, puente de piedra, puerta interior, control fronterizo con documentos | Muralla en P, con un canal interior de 20–30 bloques | Existencia; disposición interpretada |
| Cuatro puertas y torres de control | Cuatro puertas grandes; torres masivas de piedra, con cristales de agua, que regulan las compuertas; patio al pie | Cuatro puntos cardinales de la muralla | Existencia; medidas interpretadas |
| Casetas de compuerta menores | Se ven en la captura 1 | 12–16 repartidas por la muralla | Visual; número interpretado |
| Ayuntamiento | Cinco plantas, en el centro, con difusión a toda la ciudad | Isla central junto al jardín circular | Existencia; posición interpretada |
| Plaza principal y Torre del Tiempo | Concierto de Liliana, aparición de Sirius, combate con Regulus | Anillo 1 del 1.º distrito | Existencia; ubicación interpretada |
| Torres del Tiempo | Varias, de piedra, con aguja y reloj de cristal | 5, una por plaza mayor | Existencia (wiki); número interpretado |
| Posada Pluma de Agua | Posada estilo Kararagi de madera lisa, puertas correderas de vidrio, setos, camino de grava, tejado de teja; 1.er distrito | Anillo 4, cerca de P | Canon; posición interpretada |
| Compañía Muse | Gran edificio de piedra entre el 1.º y el 2.º distrito | Anillo 3, sobre la radial que los separa | Canon (wiki); anillo interpretado |
| Iglesia del Dragón Divino | 3.er distrito, dañada en la batalla | Anillo 1 del 3.º | Canon (wiki) |
| Refugios | La población se refugia durante la batalla | Uno por distrito, bajo plazas | Existencia; forma interpretada |
| Parque con fuente | Mencionado por fuente secundaria | Anillo 1 del 4.º | Fuente secundaria |
| Subsuelo y Gran Templo | Galerías bajo los canales, puerta secreta, templo con Guardián y los restos de la bruja | Bajo el centro, Y 10–45 | Existencia; trazado interpretado |
| Muelles, puentes del lago e islas | Visibles en la captura 1 | Muralla y lago | Visual |

La novela cuenta que la batalla dejó la ciudad dañada. Se construye la ciudad **intacta**, anterior al ataque.

## 8. Arquitectura, alturas y materiales

Estilo veneciano e italiano costero, el que la novela asocia a Priestella y el que muestran las capturas. Casas en hilera de 2–4 plantas; palacios y edificios públicos de 4–5. Solo los emblemáticos superan las cinco plantas.

| Uso | Paleta |
| --- | --- |
| Muralla y torres | Calcita, piedra lisa, cuarzo liso, ladrillo de cuarzo; molduras de ladrillo de piedra; agujas de pizarra con cristal de amatista |
| Fachadas | Terracota blanca, rosa y amarilla, calcita, diorita, tallo de champiñón; variación por parcela |
| Palacios ocre | Arenisca lisa y cortada, terracota amarilla, columnas de cuarzo |
| Tejados | Ladrillo, terracota roja y naranja, granito, mezclados por ruido |
| Acentos | Cobre oxidado en edificios públicos; pizarra en torretas cónicas |
| Muelles y puentes | Ladrillo de piedra, andesita pulida; balaustradas de muro de diorita |
| Amarre y alumbrado | Postes rojos de valla; farolas de hierro con faroles |
| Agua | Bioma propio de agua turquesa clara; fondo limpio de arena y piedra lisa |
| Kararagi (solo Posada Pluma de Agua y unos pocos edificios del 1.º) | Madera clara, tejado oscuro, grava, setos |

**Reglas de composición contra la repetición:**

- Parcelas de 5–11 bloques de fachada con ritmo de ventanas, balcones y chimeneas distintos.
- Planta baja con arcadas junto a los canales principales y con comercio en los anillos 3 y 4.
- Pequeños tramos de escaleras que suben a los puentes.
- Patios arbolados y árboles en los muelles, como en la captura 1.
- Alrededor de 25 edificios emblemáticos únicos y una biblioteca de módulos hechos a mano para el resto.

**Interiores en tres niveles:** emblemáticos (\~25) con diseño propio completo; notables (\~300) con \~120 interiores diseñados; viviendas, todas enterables y amuebladas con un kit de \~200 habitaciones. Ninguna habitación queda vacía.

## 9. Sistema técnico de generación y persistencia

Propuesta condicionada a la inspección del código.

La ciudad es un plano determinista: cada chunk sabe qué contiene a partir de sus coordenadas, se genera una sola vez cuando el juego lo crea y queda guardado en el propio chunk. Nunca se reconstruye al cargar el mundo.

1. **Plano maestro** en JSON: círculos, canales, calles, parcelas y emblemáticos.
2. **Módulos `.nbt`** construidos a mano en un mundo de desarrollo: fachadas, tejados, esquinas, habitaciones y emblemáticos.
3. **Tarea Gradle** que compila el plano a un índice binario por chunk: terreno, agua y fragmentos de módulo. Sin aleatoriedad en tiempo de juego.
4. **Ejecución en el juego**, a elegir tras ver el sistema de regiones: (A) una feature por chunk en biomas propios (`priestella_city`, `priestella_lake`), o (B) estructuras por sectores de 16×16 chunks, unos 170, porque un inicio de estructura gigante no se referencia más allá de 8 chunks.
5. **Persistencia:** el chunk generado se guarda como cualquier otro. Un `SavedData` con versión del plano y estado de colocación (sección 11) sirve para diagnóstico y migraciones explícitas, no para reconstruir.

**Agua:** solo bloques fuente estables; agua corriente únicamente en las cascadas. **Esclusas:** cámara con compuertas y un mecanismo del mod que sube o baja la barca entre niveles. Requiere prototipo en la fase 1. El flujo bidireccional del canon se representa visualmente.

**Fuera de alcance de la v1:** inundación funcional, dragones de agua, NPC ni ninguna criatura o entidad ambiental (confirmado) y la ciudad dañada. Se dejan ganchos.

## 10. Rendimiento y tamaño del mundo

Las cifras son estimaciones. El prototipo de un sector (fase 1) las mide antes de construir el resto, y si no cumplen los presupuestos se rediseña el módulo, no se recorta la ciudad.

**Cómo se gestionan los miles de edificios:**

- **Generación perezosa:** solo se genera lo que se visita. El disco crece con lo explorado, no con el tamaño total.
- **Módulos, no instancias:** el JAR guarda unos cientos de módulos y un índice compacto, no 6.000 edificios. El índice se carga por sectores y se descarta con una caché.
- **Interiores como bloques:** el mobiliario son escaleras, losas y trampillas, no marcos de objetos ni soportes de armadura (entidades).
- **Pocas block entities** y ninguna con tick, salvo las esclusas cuando hay una barca dentro. Sin hornos, embudos ni hogueras.
- **Iluminación elegida:** faroles donde aportan, sin inundar de luz cada habitación.
- **Sin aparición de hostiles** dentro de la muralla (decisión abierta, sección 14), lo que reduce entidades.
- **Agua estática:** el fluido corriente solo en cascadas, que se asientan al generar.
- **Paleta moderada por sección** de chunk (30–60 bloques distintos) para que el guardado comprima bien. Bajo el suelo, piedra sólida.

| Métrica | Presupuesto |
| --- | --- |
| Tiempo de generación por chunk de ciudad | ≤ 40 ms de media |
| Tamaño en disco por chunk de ciudad | ≤ 35 KB de media |
| Tamaño por chunk de lago | ≤ 8 KB |
| Block entities por chunk | ≤ 20 de media, 0 con tick |
| Mundo completo si se explorara todo | 0,3–0,55 GB |
| Aumento del JAR | 8–20 MB |

La ciudad ocupa unos 8.500 chunks y el lago con orillas unos 31.500. A distancia de render 12 se ven unos 190 bloques; la vista panorámica completa solo es posible con distancia alta o un mod de LOD. Sodium es muy recomendable.

## 11. Colocación protegida

La regla de fondo: Priestella nunca se escribe sobre un chunk ya generado sin copia de seguridad y sin una confirmación explícita. El camino normal no necesita sobrescribir nada.

**Estados** guardados en el SavedData: `NONE → RESERVED → GENERATING → COMPLETE`. Una colocación ya reservada o completada se rechaza si se repite, de modo que la ciudad no puede duplicarse.

**Pasos para un mundo existente:**

1. **Estudio (solo lectura):** un subcomando nuevo `/rezero survey priestella` (hoy existen `list`, `info`, `tp` y `retry`) comprueba toda la huella más un margen de 256 bloques. Informa de chunks ya generados en disco, solape con las demás regiones del layout y con las coordenadas fijas del mapa base (Santuario, Gran Árbol), si el punto de aparición cae dentro, jugadores dentro y espacio libre en disco frente al máximo de la sección 10.
2. **Huella sin generar:** solo entonces `retry` o la planificación inicial reservan la zona, escribiendo en `rezero_regions.properties`. No hay nada que sobrescribir, porque la ciudad se genera al crearse cada chunk.
3. **Huella con algún chunk ya generado:** esa ubicación se rechaza y el planificador busca otra. No se regenera nada. La generación retroactiva queda fuera de la v1 y sería una tarea aparte y confirmada, como exige `CLAUDE.md`.
4. **Copia de seguridad:** antes de reservar en un mundo existente se copia `rezero_regions.properties`, el único archivo que cambia, a `mzcheckpoint/backups/`.
5. **Reversión:** mientras ningún chunk de Priestella se haya generado, restaurar esa copia deshace la reserva. Una vez generado un chunk, la ciudad ya es parte del mundo y no se deshace automáticamente.
6. **Informe:** cada paso deja un registro con lo comprobado y lo decidido.

En mundos nuevos con el preset rezero\_map, el planificador la ubica la primera vez que se abre el mundo. Debe planificarse después de las regiones actuales para no cambiar dónde caen en mundos nuevos (sección 15).

## 12. Prototipo representativo antes de la ciudad completa

Antes de generar la ciudad se construye un prototipo en un mundo de pruebas aparte, nunca en tus guardados. Sirve para medir peso, rendimiento y calidad visual con datos reales. No empieza hasta que lo autorices, ni se genera la ciudad completa sin tu aprobación del diseño definitivo.

**Qué es:** una franja radial de 128 bloques de ancho (8 chunks) que sigue la vía de agua que separa el 1.º y el 2.º distrito, desde los muelles exteriores hasta el centro, con un tramo de lago y un puente. Son unos 500 chunks, alrededor del 6 % de la ciudad. Se define respecto a P, así que sirve para cualquier orientación y enseña a la vez la identidad de dos distritos.

| Pieza | Qué prueba |
| --- | --- |
| Tramo de lago, puente y muelles | Chunks de lago y agua abierta |
| Muralla, puerta con compuerta y torre de control con interior | Edificio emblemático, silueta e iluminación |
| Vía radial doble con paseo central y 4 cascadas con esclusa | Navegación en barco, mecanismo de esclusa, agua estable entre chunks |
| Cruces con los 4 canales anulares | Puentes y calles sinuosas |
| Un tramo de cada anillo, a ambos lados | Densidad, módulos e interiores de niveles B y C |
| Compañía Muse con interior completo | Emblemático de nivel A |
| Isla central con muestra del jardín y la plaza | Centro y caída de cota |
| Acceso al subsuelo y primer tramo de galería | Generación bajo tierra |

**Qué se mide y cuándo se aprueba:**

| Métrica | Cómo se mide | Umbral |
| --- | --- | --- |
| Tiempo por chunk | Cronómetro de generación por zona, media y p95 | Media ≤ 40 ms, p95 ≤ 120 ms |
| Peso en disco | Tamaño de los archivos de región por zona, frente a un mundo vacío | Ciudad ≤ 35 KB de media, p95 ≤ 60 KB; lago ≤ 8 KB |
| Block entities | Recuento por chunk y tipo | ≤ 20 de media, 0 con tick salvo esclusas con barca |
| Servidor | MSPT recorriendo la franja a pie y en barco | Sin picos sostenidos sobre 50 ms |
| Cliente | FPS con distancia de render 12 y 16, con y sin Sodium | ≥ 60 FPS a 12 con Sodium en el equipo de referencia (por definir) |
| Memoria | RAM de servidor y cliente tras 15 minutos | Sin crecimiento continuo |
| Navegación | Recorrido en barco de extremo a extremo, con las 4 esclusas | Sin bloqueos, fugas de agua ni barcas atascadas |
| Protección | Simulacro con estructuras señuelo que hacen de Santuario, Garden y Ballena Blanca | El estudio las detecta, nada se sobrescribe y la reversión restaura los archivos intactos |
| Calidad visual | Recorrido guiado y capturas comparables con las referencias | Tu aprobación |

**Extrapolación a la ciudad completa:** se mide por zona y se multiplica por los chunks de cada una: centro \~320, anillo 1 \~900, anillo 2 \~1.580, anillo 3 \~2.090, anillo 4 \~2.480, canales y muralla \~760, muelles \~370 y lago \~31.500. El resultado es la estimación de peso y tiempo, con su margen de error.

**Si no cumple**, se corrige por este orden sin tocar el radio: paleta y módulos, detalle de los interiores de nivel C, geometría de tejados y luz. Si aun así no cumple, se te presentan alternativas con cifras y decides tú.

**Puertas de aprobación:** 1) medición técnica, 2) revisión visual, 3) protección, 4) diseño definitivo. Solo tras la 4 se programa la generación de la ciudad completa.

## 13. Confirmado frente a interpretado

| Elemento | Confirmado | Interpretado |
| --- | --- | --- |
| Ciudad circular en un lago, con muralla circular | Novela, captura 1 | — |
| Perfil de estadio escalonado | Novela 5-5 | Cotas exactas |
| Cuatro distritos horarios desde la puerta principal | Novela 5-5 | Que sean cuadrantes iguales |
| Cuatro vías de agua que dividen la ciudad | Novela 5-5 | Anchura de 22 |
| Cuatro canales anulares casi equidistantes | Captura 1 (medida) | Anchuras, cotas, 16 esclusas |
| Cuatro puertas y cuatro torres de control | Novela, caps. 28 y 65 | Medidas, asignación torre–distrito |
| Puerta principal doble con río y puente | Novela 5-5 | Disposición exacta |
| Puente Tigracy | Novela 5-5 | Longitud |
| Ayuntamiento de cinco plantas en el centro | Novela, cap. 74 | Posición en la isla |
| Posada Pluma de Agua, estilo Kararagi, 1.er distrito | Novela 5-5 | Anillo y posición |
| Compañía Muse entre el 1.º y el 2.º | Wiki | Anillo |
| Iglesia en el 3.er distrito | Wiki | Anillo y plaza |
| Torres del Tiempo | Wiki | Número y lugares |
| Gran Templo bajo la ciudad | Wiki | Trazado |
| Orientación absoluta | — | Provisional: este o norte |
| Radio de 800, 6.250 edificios | — | Radio confirmado como objetivo; el resto son estimaciones justificadas en la sección 4 |
| Mercados, astilleros, almacenes | — | Añadidos por coherencia urbana y etiquetados como tales |

## 14. Decisiones que quedan abiertas

- [ ] **Orientación:** decidida, puerta principal al este. Distritos 1.º SE, 2.º SO, 3.º NO, 4.º NE; la torre de la puerta es la del 1.º.
- [x] **Escala:** radio 800 y diámetro 1.600 confirmados como objetivo, condicionados al prototipo.
- [x] **NPC:** ninguno por ahora.
- [ ] **Prototipo:** autorizar su inicio cuando llegue el ZIP, y acordar el equipo de referencia para medir FPS.
- [ ] **Cotas:** lago en Y=62 y centro en Y=49, ajustados al nivel del mar real.
- [ ] **Época:** ciudad intacta anterior a la batalla.
- [ ] **Ubicación en el mundo:** se decide tras inspeccionar el ZIP.
- [ ] **Hostiles:** sin aparición dentro de la muralla.
- [ ] **Esclusas:** mecánicas del mod (recomendado) o solo decorativas.
- [ ] **Referencias:** capturas de la posada, el Ayuntamiento, las torres y la plaza del concierto.

## Fuentes

Abiertas en su totalidad:

- [Arc 5, Chapter 5 «The Watergate City Pristella»](https://witchculttranslation.com/2018/11/28/arc-5-chapter-5-the-watergate-city-pristella/): traducción del cap. 5-5.
- [Priestella, Re:Zero Wiki](https://rezero.fandom.com/wiki/Priestella)
- [Priestella, Grokipedia](https://grokipedia.com/page/Priestella_ReZero): resumen generado por IA, solo como índice.

Consultadas por extracto de búsqueda, no abiertas:

- [Texto original japonés, cap. 5-5](https://ncode.syosetu.com/n2267be/321/)
- [Arc 5, Chapter 28](https://witchculttranslation.com/2018/11/29/arc-5-chapter-28-a-meeting-covered-in-wounds/)
- [Arc 5, Chapter 65](https://witchculttranslation.com/2019/05/10/arc-5-chapter-65-the-regret-of-liliana-masquerade/)
- [Arc 5, Chapter 74](https://witchculttranslation.com/2019/08/05/arc-5-chapter-74-fruits-of-the-battle-for-pristella/)
- [Battle for Priestella, Re:Zero Wiki](https://rezero.fandom.com/wiki/Battle_for_Priestella)
- [Población de Lugnica, Otapedia](https://www.otakumode.com/otapedia/anime/re_zero/rezero_lugnica): cifra de 200.000 no verificada.

Las cifras de Venecia y las medidas de las capturas son aproximadas.

## 15. Informe de integración (solo lectura)

Inspección del 12 de diciembre de 2026 leyendo GitHub: no se clonó ni se compiló nada, y no se escribió en el repositorio. Cada dato cita su archivo. Sustituye a la propuesta A/B de la sección 9.

### Estado del repositorio

- `main` está en `99dcb09`. `feature/worldgen-regiones` estaba en `9db9841` al empezar y pasó a `aaeda0b` mientras inspeccionaba: otras sesiones están haciendo commits ahora (árbol, ballena, pruebas de regiones). La rama `priestella` no existe todavía.
- Otras ramas: `feature/jardin-cinematicas` y varias `backup/*`.
- No se pudo compilar ni probar. `CLAUDE.md` dice que se compila en CI y que las regiones no se han probado visualmente ni con jugadores.

### Lo que ya existe y Priestella puede reutilizar

| Pieza | Archivo | Qué hace |
| --- | --- | --- |
| Feature por chunk | `worldgen/RegionFeature.java`, registrada en `NaturalWorldgen.java` | Se añade a todos los biomas del Overworld y el Nether. En cada chunk moldea el terreno y escribe solo el trozo de cada plantilla que cae en él (`setBoundingBox`). Es la opción A de la sección 9, ya implementada |
| Layout persistente | `worldgen/RegionLayout.java` | Guarda dónde va cada región en `<mundo>/mzcheckpoint/rezero_regions.properties`, escrito de forma atómica. Se calcula una vez y nunca se mueve; un archivo dañado da error, no se recalcula |
| Planificador | `worldgen/RegionPlanner.java` | Anillo de 1.500 a 10.000 bloques del 0,0, separación mínima de 256 entre huellas, reglas de bioma y relieve, búsqueda ampliable hasta 120.000 con `/rezero retry` |
| Definición de regiones | `regions/regions.tsv`, `RegionData.java` | Grupos con huella rectangular, construcciones y piezas `.nbt` de hasta 48×48 |
| Unión con el terreno | `worldgen/RegionTerrain.java` | Rampa de 48 bloques; solo retira bloques naturales |
| Comandos | `worldgen/RezeroCommand.java` | `/rezero list`, `info`, `tp` y `retry` |
| Exclusión de estructuras vainilla | `mixin/StructureKeepOutMixin.java` | Hoy solo protege el Gran Árbol (`BattleKeepOut`) |

Lo existente es de otro tamaño: 13 construcciones, 1.302 piezas y unos 75 MB de JAR (`ESTRUCTURAS_REZERO.md`). La mayor es la capital real, de 1.206 × 1.151; Priestella, con 3.200 × 3.200 incluido el lago, la multiplica por unas siete.

### Hallazgos que cambian el diseño

1. **Las regiones solo existen en mundos creados con el preset `rezero_map`.** La fuente de biomas es la vainilla envuelta, que solo marca el mundo (`RezeroRegionsBiomeSource.java`). En el mundo base copiado del mapa original (`MUNDO_BASE.md`) no actúa `RegionFeature`, así que Priestella no aparecería allí sin otro mecanismo.
2. **Los guardados con regiones no incluyen a Priestella.** Si el grupo falta en el archivo de layout, el código le da el estado `unplaced` y solo se coloca con `/rezero retry`. Esa ruta solo consulta biomas y alturas del generador, no carga chunks, y no comprueba si ya están generados. Por tanto, hoy podría reservar una zona ya explorada y dejar la ciudad cortada. La protección de la sección 11 es necesaria y no existe.
3. **Orden de planificación.** `RegionPlanner.plan` ordena los grupos por área, de mayor a menor. Priestella iría la primera y podría desplazar a las regiones actuales en mundos nuevos, porque la separación depende de lo ya colocado. Hay que planificarla la última.
4. **Reglas de ubicación.** Cada construcción necesita una regla de bioma (`RegionRules.java`; sin ella el planificador lanza una excepción) y un relieve máximo de 30 a 70. Con una huella de 3.200 bloques esas reglas apenas encontrarían sitio, porque Priestella remodela el terreno. Necesita sus propias reglas: biomas no oceánicos y relieve permitido.
5. **Terreno.** `RegionTerrain` depende de datos por columna extraídos de cada construcción (`regions/terrain/*.col.gz`) y de rampas de 48 bloques. Una cuenca de 800 bloques de radio con el lago a Y=62 exige una función de terreno analítica propia, no datos de una plantilla.
6. **Rendimiento del bucle de piezas.** `RegionFeature` recorre linealmente todas las piezas de cada construcción en cada chunk. Con 1.302 piezas es barato; con decenas de miles hay que indexarlas por chunk.
7. **Agua turquesa.** La fuente de biomas no cambia nada, así que no hay forma de teñir el agua solo en Priestella. Hace falta un mecanismo nuevo, que es un riesgo abierto.
8. **Estructuras vainilla.** No encontré, en lo leído, una exclusión general para aldeas u otras estructuras dentro de las huellas. La del Gran Árbol es específica y habría que generalizarla sin tocar su lógica.
9. **Reglas del proyecto** (`CLAUDE.md`): nada de coordenadas inventadas, nada que destruya o sobrescriba chunks existentes, y la generación retroactiva es una tarea aparte y confirmada. Por eso la sección 11 ya no incluye regenerar chunks.
10. **Orientación.** En mundos con regiones, el sitio se elige por semilla, bioma y terreno, no por geografía canon. La disposición relativa a Mathers sigue siendo una tarea pendiente (`CLAUDE.md`). Así que la orientación es una decisión estética.

### Todavía no inspeccionado

- `Las cinemáticas (cinematic/, CameraCinematicMixin), el resto de leviathan/ y realm/, y los informes INFORME_BALLENA.md e INFORME_CINEMATICAS.md. Del Jardín y de la arena de la ballena solo se leyó lo indicado en la sección siguiente`.
- Dimensiones personalizadas, `RegionBlending`, `RegionCleanup`, `RegionFilter` y el resto de archivos de estado en `mzcheckpoint/`.
- Flujo de CI y pruebas (`.github`, `tools/smoke`).

### Propuesta de integración

Reutilizar la infraestructura existente en lugar de crear otra: un grupo `priestella` que se planifica el último, con huella de 3.200 × 3.200, reglas propias, índice de piezas por chunk, función de terreno analítica y la protección de la sección 11. El grupo, el preset `rezero_proto` y las demás regiones no se modifican. Decidido: Priestella existe solo en mundos nuevos con el preset rezero\_map, no en el mundo base copiado del mapa original. Falta por decidir el mecanismo del agua turquesa.

### Jardín, Ballena Blanca y Volver por la Muerte (lectura del código, rama `priestella`)

Se leyeron `garden/GardenService.java`, `leviathan/LeviathanArena.java`, `BlockJournal.java` y `mixin/WorldMixin.java`. La rama `priestella` ya existe en GitHub y se comprobó leyéndola.

| Sistema | Qué se verificó | Consecuencia para Priestella |
| --- | --- | --- |
| Jardín de Echidna | Es una dimensión propia, `mzcheckpoint:garden`, plana y vacía. Se construye una vez, con los bloques fuera del diario, y guarda su estado en `<mundo>/mzcheckpoint/garden/` | No comparte espacio con el Overworld, así que no hay choque de coordenadas |
| Ballena Blanca | La arena tiene radio de 130 bloques alrededor del Gran Árbol en los mundos del mapa base, o alrededor del punto de encuentro (`LifausService.centre()`) en los demás. La ballena vuela dentro de ese radio | Priestella debe quedar fuera de esa arena con un margen que aún hay que fijar. En mundos nuevos hace falta tratar el punto de encuentro como zona de exclusión del planificador |
| Volver por la Muerte | `BlockJournal` registra los cambios de `Level.setBlock` mientras está activo, con un tope de 4.000.000 entradas por segmento, y solo para `ServerLevel` | Lo que escribe la generación de chunks no debería registrarse, porque esa escritura no pasa por un `ServerLevel`. Hay que confirmarlo en una prueba. Las esclusas y cualquier cambio de agua propio del mundo deben ejecutarse dentro de `BlockJournal.unrecorded(...)`, como hace el Jardín, para que una muerte no los deshaga a medias |
| Cinemáticas | Hay mixins de cámara solo del lado del cliente | Sin choque previsible, aunque no se leyeron en detalle |

La conclusión es que Priestella necesita tres cosas más en el diseño: una exclusión alrededor del punto de encuentro de la ballena, el uso de `BlockJournal.unrecorded` en el mecanismo de esclusas, y una prueba de que la generación no llena el diario.

## 16. Plan técnico del prototipo (autorizado el 12 de diciembre de 2026)

Se ejecuta desde Claude Code en la nube, porque el conector de este chat no puede escribir en el repositorio. Este chat aporta el diseño y la revisión.

### Reglas

- Solo la rama `priestella`. Nada en `main` ni en `feature/worldgen-regiones`, donde otras sesiones están haciendo commits.
- Aislado: un preset de pruebas propio. Los mundos con `rezero_map` y `rezero_proto` no cambian. La sesión debe estudiar cómo `rezero_proto` limita los grupos y replicarlo.
- No se toca el Santuario, el Jardín, la ballena, las cinemáticas ni Volver por la Muerte, salvo usar `BlockJournal.unrecorded` en las esclusas.
- Cambios mínimos en archivos existentes, y cada uno justificado en su commit. El código nuevo va en un paquete propio.
- Sin NPC, criaturas ni entidades ambientales.
- Primero caja gris (volúmenes y agua), luego detalle visual.

### Geometría de la franja

Coordenadas relativas al centro de la ciudad, con la puerta al este. La franja sigue el eje sur: x entre −64 y +64, z creciente hacia el sur. Al este (x>0) queda el 1.er distrito y al oeste el 2.º. El agua de la vía radial en cada zona coincide con la del canal anular de su borde interior.

| Tramo (z) | Zona | Suelo (Y) | Agua (Y) |
| --- | --- | --- | --- |
| 0–162 | Centro | 49 | 46 |
| 162–174 | Canal 1 | — | 46 |
| 174–322 | Anillo 1 | 53 | 50 |
| 322–334 | Canal 2 | — | 50 |
| 334–490 | Anillo 2 | 57 | 54 |
| 490–502 | Canal 3 | — | 54 |
| 502–650 | Anillo 3 | 61 | 58 |
| 650–662 | Canal 4 | — | 58 |
| 662–800 | Anillo 4 | 65 | 62 |
| 800–816 | Muralla | coronación 88 | — |
| 816–832 | Muelles | — | 62 |
| 832–990 | Lago con puente de 10–14 de ancho | — | 62 |

En cada cruce con un canal anular, el agua baja 4 bloques: son las 4 esclusas de la franja. Los valores de Y se ajustan al nivel del mar real del mundo de pruebas (63 en el Overworld vainilla).

### Etapas

| Etapa | Qué se hace | Aceptación |
| --- | --- | --- |
| P0 | Inspeccionar el estado actual de la rama; medir una región existente (la capital real) como referencia de tiempo y peso por chunk | Informe con cifras de referencia |
| P1 | Modelo geométrico puro de Priestella (zonas, canales, anchuras, parcelas) con pruebas unitarias | Las pruebas pasan: radios, anchuras y niveles coinciden con esta sección |
| P2 | Terreno analítico (cuenca, terrazas, lago) que sustituya a los datos `*.col.gz` | Sin costuras entre chunks ni sobre terreno natural |
| P3 | Agua estable y cascadas entre chunks | Sin fugas ni agua que se mueva tras generar |
| P4 | Caja gris: parcelas y volúmenes de edificios por zona | Silueta y densidad comparables con la captura aérea |
| P5 | Esclusas: probar dos mecanismos y elegir | Una barca recorre las 4 esclusas sin quedarse atascada |
| P6 | Torre de control y Compañía Muse con interior completo | Interiores recorribles y bien iluminados |
| P7 | Protección: `/rezero survey` y comprobación de chunks ya generados sin cargarlos | Simulacro con estructuras señuelo superado |
| P8 | Medición: tiempos por chunk, peso en disco, block entities, memoria | Tabla de la sección 12 rellena |

### Medición

Tiempo por chunk con un cronómetro propio alrededor de la escritura. Peso en disco con el tamaño de los archivos `.mca` antes y después, en un mundo donde solo se genera la franja. Block entities contadas por chunk y tipo. Para generar los chunks de la franja hace falta un comando de depuración solo del prototipo que los cree de forma limitada y no pare el servidor. Los FPS y la calidad visual se miden en el cliente, en el equipo de referencia.

### Entregables en `docs/priestella/`

`diseno.md` (este documento), un informe por etapa y `prototipo-medidas.md` con las cifras. Cada etapa termina en un commit pequeño, en español, y espera tu revisión antes de la siguiente.
