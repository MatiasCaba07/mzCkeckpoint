# PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md — hacer en una COPIA del mundo
1. **Entrada:** abrir `ReZero_ZeroCheckpoint` varias veces; no debe expulsar (NPE `RezeroMap.admin`). Ver logs `[mzcheckpoint]`.
2. **Migraciones:** primera apertura → `world_init.properties migration=3`; segunda apertura no repite; cortar el juego en medio de la limpieza y reabrir: reanuda (`cleanup3.txt`, respaldo en `mzcheckpoint/`).
3. **Estatua:** limpiada solo en X109..335 / Z-1350..-1111 / Y≥206; la copa del árbol intacta; command blocks desactivados (`/gamerule`).
4. **Sala del colgante:** entrada este abierta siempre; puerta oeste (tumba) sellada hasta salir del jardín; al volver del jardín se abre solo para ese jugador y queda abierta tras reiniciar/morir (Return by Death no la revierte). Probar con 2 jugadores.
5. **Entrar/salir del jardín** con el colgante, regreso, dignidad.
6. **Árbol:** `/zeromap arbol estado`, luego `/zeromap arbol caer`: cae por capas, nada fuera de la caja; reiniciar a mitad y comprobar reanudación; al final los chunks dejan de estar forzados (`/forceload query`); no se puede repetir.
7. **Ballena:** fases 60% y 30% con jugadores desconectándose/muriendo en transición; clones sin daño/recompensa/barra.
8. **Mabestias/Culto:** nidos y campamentos solo en bosque; patrullas por `dirt_path`; no dentro de zonas protegidas (Santuario, aldea, árbol); conteo de entidades (`/zeromap info`), TPS con varios jugadores.
9. **Compilar:** `gradlew clean build --stacktrace` y pegar errores.

## Ballena fases 3-5 (hacer en COPIA del mundo; `/zeroleviathan finale estado` muestra el paso)
10. **Compilar** primero (`gradlew clean build --stacktrace`) y pegar errores: APIs sin verificar listadas en INFORME_BALLENA.md.
11. **30%**: clones desaparecen (ninguno queda: `/zeroleviathan info`), cámara presenta a la original; probar tres veces: (A) flecha/bola de nieve a la cabeza, (B) salto + golpe a la cabeza (en el suelo debe avisar), (C) no hacer nada 35 s → resolución asistida. Mismo resultado; no se repite; con 2 jugadores solo cuenta el primer golpe.
12. **Fase herida**: textura sangrante, partículas en el ojo, ataques más rápidos, jinetes siguen funcionando. Reiniciar el servidor en 30% y en 20% exactos: la transición debe disparar sola.
13. **20%**: fauces, construcción de la cámara en (270,250,-1230) sin tirones; todos los participantes entran; romper/colocar bloques adentro NO funciona; 3 válvulas (5 golpes c/u) → núcleo rojo → 24 golpes; contracción cada 15 s (agacharse evita el daño); morir dentro (respawn y reingreso), desconectarse y volver, reiniciar con núcleo expuesto, Return by Death dentro.
14. **5%**: ballena inmune, expulsión a la base del árbol, Cuña recibida (una por jugador), tirarla al suelo y volver a recibirla, clic derecho en la base (dos jugadores a la vez: una sola ejecución), QTE (fallar a propósito → repite), caída por capas con la ballena encima, muerte de la ballena, tocón permanente (madera ≤Y79), cámara de cámara interior desmontada, `/forceload query` vacío, Cuña purgada de inventarios.
15. Reiniciar el servidor en cada paso (EYE, ENTRY a mitad de construcción, INSIDE, TREE, QTE, FALL a mitad) y comprobar reanudación sin estados contradictorios.
16. Rendimiento (TPS) durante la construcción del interior y la caída; paquetes de partículas del ojo.

## Corrección final 2026-12-08
17. Construir una cabaña de roble (madera y hojas) y un cofre dentro de la caja del árbol (X80..211, Z-1350..-1230) y provocar la caída: solo debe desaparecer el árbol; el tocón (madera Y<=79) queda; `/zeromap arbol estado`.
18. Reiniciar el servidor a mitad de la caída: se reanuda sin borrar nada ajeno; `/forceload query` sin chunks forzados al terminar y tras apagar.
19. Corromper `mzcheckpoint/whale_finale.txt` (borrarlo, truncarlo): debe aparecer RECOVERED en el log y seguir en el mismo paso; corromper también `whale_finale.bak`: MODO SEGURO (ballena inmune, nadie atrapado) y `/zeroleviathan finale recuperar INSIDE`.
20. Quitar `great_tree.bin` del JAR de prueba: la caída no debe arrancar y la Ballena debe terminar sola con error en el log.

## Cinemáticas (hacer en COPIA del mundo; `/zeroescenas probar <escena>` permite ver cada plano sin pelear)
21. **Compilar** (`gradlew clean build --stacktrace`) y pegar errores: APIs nuevas sin verificar en COMPILAR_EN_PC.md.
22. **Intro**: aviso lejano que corta, silencio, rugido; cámara 3ª persona con el modelo del jugador visible; sombra; la ballena se arma pieza por pieza sin parpadeo ni duplicado; título BALLENA BLANCA; regreso suave; el combate arranca. Con niebla 70% ¿se ve el ensamblado a 55 bloques? (si no, acercar `sx*62` en SceneBuilder.intro).
23. **Clones**: retirada con cámara, silencio hasta t=80, siluetas, pistas (destello+retumbar) durante el combate; clones sin barra/daño/premio.
24. **30%**: clones se desarman; cámara: clon → cielo → original → cabeza → ojo; ventana de 30 s empieza al terminar; variantes A/B/asistido (encuadre propio, mismo resultado).
25. **Herida** (150 ticks) y **entrada** (tragada, negro) — ¿el interior se construye antes de 120 ticks? (si no, se ve un salto).
26. **Interior**: recorrido de válvulas, plano por válvula, tercera válvula (110 ticks, núcleo), contracciones sin cámara.
27. **Apagado del núcleo → árbol → Cuña → QTE** (cada ronda: reacción corta sin bloquear; fallar repite) → retroceso → caída (¿coinciden impacto y plano? ajustar FALL_MIN y duraciones).
28. **Multijugador** (2+): cámara propia, una sola ballena; uno se desconecta en plena escena: nada se bloquea; entrar tarde: estado correcto; morir en escena: se libera el bloqueo; Return by Death sigue igual.
29. `/zeroescenas saltar` y `global on`: sin cámara/título/bloqueo, mismas fases/vida/progreso.
30. Sonidos: volumen y distancia (attenuation_distance en sounds.json), carácter de los rugidos; regenerar si no convencen.
31. Satella v15 (proyectada desde la hoja de referencia): ¿rostro, cabello, capucha, broches y ribetes se ven como la hoja? ¿Altura y proporcion? Recordar `/zerosombra 100`.
32. TPS durante escenas (partículas de pistas, sombras) y que los chunks forzados se liberen al terminar.


## M1: Olor de la Bruja (11-dic-2026)
1. `/zerowitch status` muestra el total, el sedimento y el olor fresco; con un mundo antiguo, el total es el mismo que antes de actualizar.
2. `/zerowitch scent 0`: no hay sombra en los bordes. Con `scent 450` / `750` / `950` la sombra crece y se nota más de noche o en cuevas que de día.
3. Morir y volver: la sombra es más intensa justo después y se atenúa en los minutos siguientes.
4. En el Jardín de Echidna no hay sombra, eventos ni susurros. Al salir, la sombra vuelve con un fundido.
5. Durante la cinemática de Return by Death y las del Jardín no se dibuja la sombra. Con F1 tampoco.
6. Multijugador: cada jugador ve solo su propio nivel.
7. Los monstruos vanilla ya no te persiguen por el olor; los Wolgarm sí reaccionan, como antes.
8. Sombra: `/zerosombra 0`, `50` y `100` cambian solo lo visual (`/zerowitch status` sigue igual). El centro nunca se oscurece y la barra rápida y la vida quedan encima.
9. Sombra en combate: al recibir daño, al atacar o con un hostil cerca, se retira en ~1 s y vuelve despacio al terminar.
10. Sesión larga (1-2 h) con el olor alto: comprobar que no cansa la vista ni distrae. Si molesta, bajar `ShadowVeil.MAX_OPACITY`.
11. Archivo `<mundo>/mzcheckpoint/witch.properties`: cambiar `freshHalfLifeMinutes` y reiniciar; `/zerowitch status` muestra la nueva vida media.
12. Rediseño de la sombra: se ve como una presencia que invade los bordes y no como un marco o un filtro. El movimiento no distrae: lo ideal es notarlo solo al prestar atención. No se ve ningún salto cuando la secuencia vuelve a empezar (unos 32 s para el borde y 62 s para el frente).
13. Rendimiento: con la sombra al máximo, los FPS son iguales que con `/zerosombra off`. Probar también con Sodium e Iris si se usan.
14. Maldicion: que un Wolgarm te muerda (sin Return by Death) y comprobar `/zerocurse status`; 10 min despues (12000 ticks) empieza el drenaje (Debilidad, Hambre, dano suave, aullido lejano del lanzador). Matar al lobo la rompe.
15. Dos lobos que te muerdan = dos maldiciones; solo se rompe la del que muere.
16. Return by Death a un checkpoint anterior al mordisco: la maldicion desaparece; si moriste tras matar al lobo, vuelve ligada y el lobo reaparece.
17. Cerrar y abrir el mundo: las maldiciones siguen (`curses.zwc`). Un lobo maldiciente no desaparece al alejarse.
18. Cristales: refuerzos de manada y eventos del ecosistema no aparecen dentro del perimetro protegido.
19. Con olor alto (`/zerowitch scent 900`) y sin tocar la config: no aparecen susurros, pulsos, mensajes ni figura de sombra; la sombra visual y las mabestias siguen reaccionando.
20. Poner `ambientManifestations=true` en `witch.properties` y reiniciar: vuelven los eventos antiguos.
21. `/zerowitch hand`: unos 5 s de latido, animales quietos y brazos de sombra que suben y se retiran suavemente. Comprobar que se ve bien (el dibujo es una primera versión), que no molesta y que `/zerosombra 0` lo oculta. Con olor >= 700 debe ocurrir solo, muy rara vez.
22. De noche/en cueva: los ojos del Wolgarm brillan en rojo sin que el modelo se ilumine; los de la Rata se ven muy pequenos (si queda chafa, hay que repintar la cara de la rata).
23. Animaciones: el Wolgarm galopa al correr, abre la mandibula al morder; el Wagpig se balancea; la Rata recoge las patas. Revisar que no haya patas rotas/atravesadas.
24. Con olor >= 400 (/zerowitch scent 500) en un bosque, de noche: tras un rato se oye un aullido lejano y otro que responde; con olor >= 700 a veces despues aparece una manada que te sigue desde lejos. `/zeroevento fire omen_howl|watcher|stalking_pack` para forzarlos. Matar al lider: `/zeroevento status` debe mostrar una zona de calma. Return by Death: el historial posterior al checkpoint se borra.
25. Audio: con /zerowitch scent 500 se oye un zumbido muy grave que entra despacio; con 900 se suma un coro lejano y a veces hay silencios de 12-20 s. /zerosonido 0 lo apaga. En combate baja rapido. Con /zerowitch hand: silencio y latidos. Juzgar si el volumen/timbre se siente bien y no molesta.
26. /zeroevento fire shadow_crossing: una silueta oscura cruza corriendo a unos 38 bloques, con pasos sordos, y desaparece. distant_silhouette: figura quieta muy lejos que se esfuma si la miras. vanishing_presence: algo a tu costado que desaparece en cuanto lo miras. Comprobar: otro jugador NO la ve, no se puede golpear, no aparece tras reiniciar el mundo, y que el aspecto no sea chafa (modelo/textura nuevos).

27. Satella (apariciones): `/zeroevento fire shadow_crossing|distant_silhouette|vanishing_presence`; revisar modelo, pelo, vestido, brillo, que flote.
28. Omen howl audible: `/zeroevento fire omen_howl`; watcher: `/zeroevento fire watcher` (rata + aullido de respuesta ~15-27 s despues).
29. Niebla/mano: si no se ven, ejecutar `/zerosombra debug` tras `/zerowitch scent 900` y pasar la linea.
30. Sonido de presencia en oleadas (no constante) y sonidos de ataque/golpe/carrera de mabestias.
31. Satella v15 (proyectada desde la hoja de referencia): ¿rostro, cabello, capucha, broches y ribetes se ven como la hoja? ¿Altura y proporcion? Recordar `/zerosombra 100`.
