# Plan de implementación y pruebas (Etapa 2)

Los pasos son el orden interno de la Etapa 2. **Compilar y ejecutar lo haces tú o se hace con tu autorización.**

| # | Paso | Se acepta cuando |
|---|---|---|
| 1 | Base: compilar el proyecto actual | Se sabe qué falla antes de tocar nada |
| 2 | Motor de diálogos común | `EchidnaSim` igual; ceremonia igual en juego |
| 3 | API de checkpoints, estado de campaña, modo seguro | Pruebas puras; muerte y reinicio coherentes; sin duplicados en LAN |
| 4 | Prueba vertical: Alden y una misión | Morir, salir y volver sin errores |
| 5 | Región Valdoria | Persiste; las otras regiones no se mueven |
| 6 | NPC, rutinas, resto de diálogos | Sin duplicados al recargar |
| 7 | Enciclopedia y objeto | Desbloqueo y apertura en ambos lugares |
| 8 | Capítulos I–III y maldición | Recorrido completo |
| 9 | Cristales por sector y gema | Sectores independientes |
| 10 | Ataque | Se repite sin restos |
| 11 | Lobo Gigante | Cada ataque se puede evitar |
| 12 | Cinemáticas, sonido, capítulo VII | Control siempre devuelto |

## Pruebas puras nuevas (`tools/.../*Sim.java`)
Campaña (transiciones, códec, recompensas únicas, restauración), diálogos (sin nodos huérfanos ni callejones), plano de Valdoria (dentro de la huella y del radio), planificador (las demás regiones no cambian), fases del jefe, sectores de cristales.

## En juego
Inicio · NPC · generación · 5 conversaciones con opciones · misiones · gemas · ataque · jefe y fases · recompensas · enciclopedia · Return by Death · desconexión · recarga · 2 jugadores.

## Regresión
Echidna, Jardín, ceremonia, Return by Death, checkpoints, `/checkpoint`, `/zerorealm reset`, `/zerobarrier tp|info`, Mabeasts, Culto, Ballena, Árbol, Santuario, barreras, cristales, recursos.

## Entrega
JAR si compila, registro de cambios e informe de pruebas. `CLAUDE.md` dice que el ZIP de respaldo no hace falta; si lo quieres completo, se genera al final.

## Contenido sin resolver todavía
Texturas y modelos de 11 personajes y del lobo, plantillas del pueblo, música. Deben ser originales; la calidad visual necesita tu revisión.
