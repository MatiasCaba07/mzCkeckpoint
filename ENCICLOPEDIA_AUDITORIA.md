# Enciclopedia de ZeroCheckpoint — auditoría y propuesta (sin implementar)

Rama `feature/enciclopedia` (desde `main` cbf892a). Nada de esto está implementado todavía.

## 1. Lo que existe hoy (medido en el código)
- **Entidades registradas:** Ballena Blanca (`LeviathanEntity`, más partes y rayo internos que no van al libro), Wolgarm, Black Winged Rat, Wagpig, Echidna, ShadowFigure (Bruja), 7 culistas (común, adepto, líder, versiones femeninas de los tres, campeón). Las Mabeasts tienen spawns por bioma en `MabeastEntities` (bosques, taiga, bosque oscuro): son datos reales que el libro puede mostrar.
- **Ítems:** 74 definiciones en `assets/mzcheckpoint/items/` (~49 registrados en código). Los que no son bloques decorativos: Cuña de Resonancia, Látigo (guiltywhip), Pendiente del Jardín, Cristal de Protección, 3 Evangelios, Libro mayor, Mapa y Órdenes del Culto, Pluma negra, placa de resonancia de Flugel. El resto son bloques (Santuario, Jardín, Ballena, ecosistema).
- **Recetas:** solo 2 (`garden_pendant`, `protection_crystal`). La sección de crafteo será corta; no se inventan recetas.
- **Lugares:** `regions.json` (8 grupos) y estructuras extraídas: Santuario, Gran Árbol, Templo de Petelgeuse, Capital Real, Territorio de Mathers, Desierto de Augria, regiones independientes. Más el Jardín, el Estómago de la Ballena y las zonas de Lifaus.
- **Magia/poder:** `power/` (estado por jugador con `AttachmentType` de Fabric, persistente) y `AbilityBook`; `witch/` (presencia, olor, velo); `memory/` (MemoryBook con archivo por jugador).
- **Pantallas:** solo 2 (`GospelScreen`, `SanctuaryScreen`, 393 líneas). No hay ninguna pantalla que dibuje una entidad en 3D en la GUI.
- **Logros:** `whale_root` / `whale_fall`.
- **Mod de referencia (Cinematic Interactions / Immersive Cinematics):** no está en el repo ni se proporcionó el JAR. No puedo estudiarlo; la propuesta no depende de él.

## 2. Propuesta técnica
- **Ítem "Enciclopedia"** (ítem propio, stack 1). Clic derecho abre `EncyclopediaScreen` (cliente). Cierre con Esc; apertura breve (≈0,6 s) interrumpible con cualquier tecla.
- **Datos:** el catálogo de entradas va en JSON (`data/mzcheckpoint/encyclopedia/*.json`), generado/validado a partir del código y los recursos (stats de atributos, biomas de spawn, drops, recetas reales). Un test (`tools/`) comprueba que cada entrada apunte a una entidad/ítem/receta que exista y que no haya datos sin respaldo.
- **Descubrimiento por jugador:** `AttachmentType` persistente (igual que `PowerState`), un conjunto de ids por jugador, sincronizado por un payload solo a ese jugador. Disparadores: acercarse/ver una criatura, recoger un ítem, entrar a una región, desbloquear una receta, hitos (ballena, Garden, Santuario). Entradas sin descubrir = silueta/ficha bloqueada sin texto.
- **Modelos 3D:** se crea en el cliente una instancia de la entidad (`EntityType.create`) y se dibuja con las APIs de GUI de 1.21.11 (rotable con el mouse, animación idle). Es la parte de más riesgo: esa API no se puede compilar aquí (Maven 403), se verifica en CI y en tu juego. Si una criatura no se deja renderizar en GUI, se muestra su textura/imagen real, sin inventar.
- **Animaciones:** interpolaciones con tiempos configurables (`EncyclopediaConfig`): apertura, fundido entre categorías, paso de página deslizado, aparición progresiva. Sonidos propios sintetizados (como los de la ballena). Sin copiar assets de otros mods.
- **Arte:** texturas procedurales como las de la barra de vida (fondo oscuro, detalles dorados/plateados, azul luminoso).

## 3. Bloques de entrega (cada uno compila en CI y se prueba antes del siguiente)
1. Ítem + pantalla base + portada + categorías + animaciones de apertura/navegación + guardado de descubrimientos (sin contenido todavía).
2. Bestiario con modelos 3D (Ballena, Mabeasts, Echidna, Bruja, culistas).
3. Objetos y Fabricación (las 2 recetas reales).
4. Lugares y Dimensiones.
5. Magia y Autoridades (solo lo que existe en `power/` y `witch/`).
6. Historia y Registros (a partir de textos ya presentes en el mod; sin spoilers).

## 4. Límites honestos
- No voy a poder abrir el juego: lo visual y lo 3D lo ves vos; yo entrego compilado en CI + tests puros del catálogo y del guardado.
- "Probar dentro de Minecraft", "clean build" local y el ZIP final no los puedo hacer aquí (el CLAUDE.md además dice que no hace falta ZIP).
- Magia, historia y personajes del universo Re:Zero que no estén ya escritos en el mod no se inventan: quedan como entradas vacías no mostradas, o se escriben solo si me das el texto.

## 5. Estado del Bloque 1 (hecho)
- `encyclopedia/`: ítem `mzcheckpoint:encyclopedia` (solo por `/zeroenciclopedia dar`, admin), descubrimientos por jugador (attachment persistente, sobreviven a la muerte y NO los toca Return by Death), payload solo al jugador, comandos `dar`, `desbloquear <id>`, `desbloquear_todo`, `reiniciar`.
- Catálogo (`EncyclopediaCatalog`): solo entradas con respaldo real (10 criaturas, 9 objetos, 2 recetas, 7 lugares). Magia e Historia: 0 entradas (la pantalla lo dice, no se inventa).
- Pantalla `EncyclopediaScreen`: apertura animada (panel crece + fundido), portada, tarjetas de categoría que entran escalonadas, listas con cambio de página deslizado, entradas bloqueadas como "???", brillo dorado al desbloquear, motas discretas; tiempos en `EncyclopediaConfig`. Un clic salta la portada.
- Sonidos: por ahora los de vanilla (pasar página). Los propios, en un bloque posterior.
- NO incluido aún: modelos 3D, fichas con texto, texturas propias, animación del personaje al abrir.
- Verificación: compila en CI; `EncyclopediaSim` (86 comprobaciones: ids únicos y que cada entrada exista en lang/items/recetas/regiones). NO visto en el juego.

## 6. Estado del Bloque 2 (hecho)
- Fichas del Bestiario (`EncyclopediaSheets`): 9 criaturas con 5 pestañas (Resumen, Conducta, Hábitat, Habilidades, Datos). Todos los números salen del código: atributos de cada entidad, reglas de aparición de `MabeastEntities`, constantes de `MabeastRules`. Ninguna tiene tabla de botín propia, y la ficha lo dice.
- Modelo 3D: el renderizador real de cada entidad, dibujado dentro de la pantalla (`EntityRenderDispatcher#extractEntity` + `GuiGraphics#submitEntityRenderState`, firmas comprobadas con `javap` en CI). Gira solo despacio y con los botones ◀ ▶. Si una entidad no se deja dibujar, la pantalla dice «Modelo 3D no disponible» y deja el motivo en el log (`[ZeroCheckpoint] Enciclopedia: ...`). La Ballena Blanca y la Silueta de sombra son los casos dudosos: la silueta no tiene modelo a propósito.
- Descubrimiento por vista (`EncyclopediaDiscovery`): cada segundo se revisan las criaturas del mod cercanas; si el jugador las ve (línea de visión) dentro del radio de la ficha, se desbloquea. La silueta de sombra no se descubre sola (solo por comando).
- Rueda del mouse: desplaza el texto largo de una pestaña.
- Verificación: compila en CI; `EncyclopediaSim` 175 comprobaciones (cada criatura tiene ficha, cada modelo es una entidad existente, textos de largo razonable). NO visto en el juego: el dibujo 3D, la rotación y los textos largos en ventanas chicas están sin ver.

## 7. Estado del Bloque 3 (hecho)
- Objetos: 10 fichas (Cuña, Guiltywhip, Colgante, Cristal de Protección, 3 Evangelios, 3 documentos del Culto) con 5 pestañas (Resumen, Función, Obtención, Variantes, Datos). Datos del código: atributos del látigo, rarezas, probabilidades de aparición en cofres del Culto (35/75/90 % documentos; evangelios por nivel), regla del colgante para entrar al Jardín. El crédito de hahueuh/NoiiLive del látigo aparece en su ficha.
- Fabricación: las 2 recetas reales, leídas del propio JSON del mod (`data/mzcheckpoint/recipe`), así que la pantalla no puede mostrar una receta que no exista. Animación: los ingredientes aparecen uno a uno, se encogen hacia el centro mientras corre una luz, y el resultado aparece con destello (en bucle). Pestañas: Receta, Materiales, Resultado. No se craftea desde el libro.
- Objetos en pantalla: el ítem real (con su modelo propio) grande, con flotación suave. No es un modelo 3D girable: los objetos del mod son ítems planos.
- Descubrimiento: cada segundo se revisa el inventario; al tener por primera vez un objeto del mod se registra su ficha y la de su receta (si la tiene).
- Verificación: compila en CI; `EncyclopediaSim` 282 comprobaciones (toda entrada de Objetos/Fabricación tiene ficha, el ítem existe, nombres de pestañas). NO visto en el juego (iconos escalados, animación de receta, textos largos).

## 8. Estado del Bloque 4 (hecho)
- Lugares: 8 fichas (Santuario, Jardín de Echidna, Bruma de la Corona, Gran Árbol, Templo de Petelgeuse, Capital Real, Territorio de Mathers, Desierto de Augria) con 5 pestañas (Resumen, Dimensión, Criaturas, Recursos, Exploración). Datos: tamaños del manifiesto de estructuras, reglas de `StructureService`, `BarrierService`, `ForestService`, `GardenService` y `LifausService`. Sin coordenadas (dependen del mundo). Las regiones del mapa dicen que solo se colocan en el preset «RezeroMap» (en desarrollo).
- Imagen: un plano proporcional de la huella real (con luz que barre y cuadrícula) y, para el Jardín, una colina sobre el vacío. Es un esquema de tamaño, NO un render del lugar.
- Descubrimiento por visita: Jardín (estar en su dimensión), Bruma de la Corona (estar en su bioma), Santuario (a menos de 40 bloques del atril). Las regiones del mapa (Gran Árbol, Templo, Capital, Mathers, Augria) todavía no tienen detector: solo por comando.
- Verificación: compila en CI; `EncyclopediaSim` 366 comprobaciones. NO visto en el juego.
- Criaturas por lugar: solo donde el código las define (Jardín: Echidna; Bruma: Ballena Blanca). En el resto se dice que no hay criaturas propias definidas.

## 9. Estado de los Bloques 5 y 6 (hechos)
- Magia y Autoridades (6 fichas): Retorno por Muerte, Olor de la Bruja, Factores de Bruja, Autoridad de la Pereza, Habilidades y ranuras, Maldición del Wolgarm. Más el objeto Caja del Sabio en Objetos.
- Historia y Registros (3 fichas): Registro de Memorias, Culto de la Bruja, La Bruja de la Envidia.
- Todo sale del código y de los documentos del repo (`OLOR_DE_LA_BRUJA.md`, `CULTO.md`, `sin/`, `sloth/`, `mabeast/CurseBook`, `memory/`, `power/`). Lo que NO existe en el mod no aparece: no hay Maná/Od, hechizos, espíritus ni contratos (el código solo menciona «maná» en la maldición del Wolgarm). Y no se inventó historia del mundo: la sección tiene solo lo que está escrito en el mod.
- Cada ficha tiene su emblema animado propio (anillo de runas, estrella giratoria, núcleo que late y chispas; color y puntas distintos por entrada). Es un símbolo procedural, no una ilustración.
- Descubrimiento: se registran cuando el jugador conoce el sistema (primera muerte, olor ≥150 u ≥400, habilidades de la Pereza, maldición activa, primera memoria, objetos/criaturas del Culto).
- Cambio mínimo y de solo lectura en un sistema existente: `CurseService.isCursed(UUID)`.
- Verificación: compila en CI; `EncyclopediaSim` 483 comprobaciones. NO visto en el juego.

## 10. Rediseño de la interfaz (2026-12-27)
Panel más grande (hasta 540x320), progreso global arriba a la derecha, tarjetas con barra de progreso y acento por sección, filas más altas y adelanto de la ficha real al pasar el cursor (primera pestaña). Sin datos nuevos: todo sale de las fichas existentes. Compila en CI; no visto en el juego.

## 11. Fondo "Las manos de Satella" (2026-12-27)
Textura propia `textures/gui/encyclopedia_bg.png` (1200x720), generada por `tools/gen_enciclopedia_bg.py` (manos de sombra de diseño propio, reflejos violetas, humo, centro despejado; sin rostro, logos ni texto). No se copió ninguna imagen de referencia. En pantalla se mueve lento y "respira". Compila en CI; no visto en el juego.

## 12. Obtención (2026-12-27)
Además del comando, el libro se entrega UNA vez por jugador al entrar a la sala que se abre tras salir del Jardín (mundo RezeroMap; `TombDoor` -> `Encyclopedia.giveBookOnce`, marca persistente interna "_libro_entregado"). No se inventaron coordenadas: se usa el vano de la puerta de la tumba (`MapSanctuary.TOMB_*`) y unos bloques hacia el oeste. Si lo perdés, solo por comando. Compila en CI; no probado en el juego.
