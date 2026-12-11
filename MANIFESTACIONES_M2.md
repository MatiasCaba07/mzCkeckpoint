# M2 — Apariciones sobrenaturales (rework canon primero)

Estado: **escrito, sin compilar en Gradle (solo CI), sin probar en Minecraft.** `ScentSim` 48/48.

## Qué es canon (fuentes consultadas: TV Tropes, recap del arco 4; wiki de Re:Zero, episodio 35)
| Manifestación de la Bruja de la Envidia | Estado |
|---|---|
| Miasma/olor: lo perciben mabestias, el Culto, Rem, Garfiel, Ryuzu; no Subaru | Canon. Ya en M1 (olor + `MabeastGoals`). |
| Revelar el Retorno por Muerte: mano negra aplasta el corazón (confirmado solo en Emilia; reglas exactas desconocidas) | Canon, **sin implementar**: espera tu aprobación de `OLOR_DE_LA_BRUJA.md` §6. |
| Tras contárselo a Echidna, fuera del castillo: masa de sombra negra (Satella poseyendo a Emilia) intenta consumir el Santuario | Canon, ligada a la trama del Santuario (zona excluida): no se toca. |
| Sombra que envuelve/inmoviliza (Garfiel, Ram, aldea) y "I love you" repetido dentro de ella | Canon, escena de arco: pertenece al sistema de recuerdos/cinemáticas (otra instancia). |
| Susurros al azar, pulso de oscuridad, mensajes ("algo te sigue"), figura de sombra que huye al mirarla, sonidos del Warden | **NO canon**: terror genérico inventado por el mod. |

## Decisión
Por tu orden (fidelidad total, sin sistemas antiguos): el director de manifestaciones ambientales (`WHISPER`, `DARK_PULSE`, `MESSAGE`, `APPARITION_NEAR/VISITED`) queda **apagado por defecto**, no borrado. Se reactiva con `ambientManifestations=true` en `<mundo>/mzcheckpoint/witch.properties` (mundos existentes: la clave falta, así que quedan apagados). `/zerowitch event <nombre>` (solo un jugador/LAN) sigue sirviendo para probarlas.
La presencia de la Bruja ya se siente por lo canónico: el olor (sombra visual sutil de M1, reacción de mabestias, maldición del Wolgarm).

## Qué NO se inventa
No añado apariciones nuevas: el canon no describe manifestaciones espontáneas de la Bruja fuera de los casos de la tabla. Lo que se pueda implementar fielmente (mano negra al revelar el Retorno por Muerte) depende de tu decisión sobre el tabú.
