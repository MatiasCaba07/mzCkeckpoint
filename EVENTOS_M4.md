# M4 — Acontecimientos dinámicos del mundo (construido desde cero)

Estado: **escrito; compilación y pruebas en CI (ver commit); NO probado en Minecraft.** `WorldEventSim` 29/29.

## Idea
El mundo reacciona al **olor de la Bruja** (canon: las mabestias lo perciben y se sienten atraídas) con sucesos que tienen **razón, presupuesto, rastro y reversibilidad**. No es un temporizador al azar.

## Canon vs adaptación
| Elemento | Estado |
|---|---|
| Las mabestias perciben el miasma de la Bruja y acuden a quien lo lleva | Canon (base de todo el sistema) |
| Matar al líder de una manada la hace retirarse; esa zona queda tranquila un día | Adaptación (la retirada ya existía; la calma persistente es nueva) |
| Presagio (aullido lejano + respuesta), rata vigía, manada que acecha; cooldowns, presupuesto, sesgo nocturno | Adaptación documentada. El canon no describe eventos programados de mabestias. |

## Sucesos (`WorldEventBook.Kind`)
- **OMEN_HOWL** (solo sonido): olor nivel 2+; ~0,8 % por comprobación de 10 s (x2 de noche, x1,6 con nivel 3+). Un aullido a ~75 bloques y, 3-6 s después, otro que responde desde otro ángulo (las manadas se comunican). Enfriamiento 15 min.
- **WATCHER**: nivel 2+, solo bosque/taiga. Una Rata Alada Negra aparece a 28-40 bloques y vigila (su conducta ya existente: curiosidad y alarma a los Wolgarm). Enfriamiento 30 min.
- **STALKING_PACK**: solo como consecuencia de un presagio, con olor nivel 3+, en bosque, 60 % de probabilidad, 1-2 min después. Líder + 1-2 Wolgarm a 48-64 bloques, fuera de la vista, **sin objetivo**: siguen el olor con su cerebro normal (no aparecen encima de nadie). Enfriamiento 40 min.
- Presupuesto: 6 min entre dos sucesos para un jugador; máx. 4 en 2 días de juego. Nunca con hostiles a 24 bloques, con menos de 4 corazones, en creativo/espectador, fuera del Overworld ni a menos de 96 bloques del Santuario. Los puntos de aparición respetan cristales y Santuario.

## Consecuencia persistente
Al morir el líder de una manada se registra una **zona de calma** (160 bloques, 1 día): ahí no hay presagios ni manadas. Se guarda en `<mundo>/mzcheckpoint/events.zwe` (formato `ZWE1`, líneas ilegibles se ignoran) junto con el historial por jugador.

## Return by Death
El listener de `Rewind` borra del jugador los sucesos posteriores al checkpoint y las calmas fijadas después (el líder vuelve a vivir); cancela sus temporizadores pendientes.

## Multijugador / rendimiento
Todo por jugador; una comprobación cada 10 s por jugador elegible (barata); sin entidades permanentes; el temporizador omen→manada es transitorio (un reinicio en ese minuto lo pierde, sin daño).

## Admin
`/zeroevento status|fire <omen_howl|watcher|stalking_pack>|clear` (solo un jugador/LAN u operadores).

## Límites honestos
Los sonidos usan `howl_far` ya existente; no hay recursos de audio nuevos (M6). Las "alteraciones ambientales" y "encuentros excepcionales" del encargo original no se inventan sin canon que las respalde: quedan fuera hasta que decidas.
