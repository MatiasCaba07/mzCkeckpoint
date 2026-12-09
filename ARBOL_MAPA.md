# ARBOL_MAPA.md: Gran Árbol del mapa (Etapa 3, solo medición; 2026-12-05)

**Estado: medido en los archivos del mapa. Nada del árbol se modificó ni se integró todavía. Sin compilar ni probar en Minecraft.**

## Medición (regiones del repo, bloque por bloque)
- Eje del tronco: X ~152.5, Z ~-1287.5; suelo en Y72; el tronco es `oak_wood` (corteza en todas las caras).
- Raíces: Y71..80, X 99..197, Z -1328..-1237. Tronco y ramas: 44.863 bloques, Y71..191. Hojas: 152.775 (`oak_leaves`, 5 `dark_oak_leaves`), Y69..207.
- Caja completa: X 80..211, Y 69..207, Z -1350..-1230 (`map/MapTree`). La ballena de bloques del mapa empieza arriba (Y>=206, X 105..340, Z -1355..-1105).
- La Etapa 1 conservó la copa entera (152k hojas). El lugar `/zeromap tp arbol` ahora apunta a 152,73,-1288.

## Qué depende del árbol antiguo (auditado)
`LifausService` busca un sitio por semilla, crea bioma, pradera y arena y construye el árbol con `GreatTreeModel` (procedural, altura 152). La caída, la placa de la arena,
el punto de aproximación y la bisagra salen de ese modelo. En mundos de mapa todo eso está pausado desde la Etapa 1.

## Integración (Etapa 3, 2026-12-05; sin compilar ni probar en Minecraft)
- **Sitio fijo:** en mundos de mapa `LifausService.load` crea el sitio validado en (152,-1288), base Y72, sin búsqueda, sin bioma ni pradera ni arena generadas. `LifausService.centre()` (usado por la Ballena, las cinemáticas y la niebla) ya devuelve el árbol del mapa. El árbol antiguo no se construye (`work()` sigue pausado en mundos de mapa) y no hay nada que eliminar: nunca se construyó ahí.
- **Caída (`map/MapTreeFall`):** `MapTreeFall.start(server)` es el gancho para la fase final de la Ballena (también `/zeromap arbol caer|estado`, solo admin). Usa `LifausService.beginFall/completeFall`, así que el estado INTACT/FALLING/FALLEN y `fallen.flag` persisten y el árbol no vuelve ni se reconstruye. Se derrumba de la copa al suelo, una capa cada 2 ticks (~8 s en total), quitando SOLO `oak_wood`, `oak_leaves` y `dark_oak_leaves` dentro de la caja (verificado: la estatua de la ballena usa lana y terracota, no se toca). Sin drops ni actualizaciones de vecinos. El progreso se guarda en `mzcheckpoint/lifaus/mapfall.txt` y se reanuda tras reiniciar. Return by Death no lo deshace (`BlockJournal.unrecorded`).
- **Limitaciones:** es un derrumbe controlado, no una caída con rotación del tronco (eso pide una instantánea de bloques). Hojas de roble puestas por jugadores dentro de la caja también se quitan. **La Ballena todavía no llama a `MapTreeFall.start`**: falta conectar su fase final (no está documentado dónde termina esa fase; hay que indicarlo o probarlo).
- Pendiente: cuando se instale el mundo, la estatua de la ballena y los bloques de comandos originales siguen ahí (migración 3).
