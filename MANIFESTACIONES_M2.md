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

## Actualización: M2 reconstruido desde cero (orden del usuario: "hacer todo desde 0")
Lo antiguo (susurros, pulsos, mensajes, figura) queda apagado; el sistema nuevo se llama **La mano de la Envidia**, basado en la escena canónica de la mano negra de Satella y el tiempo detenido al revelar el Retorno por Muerte.
- **Qué hace (ADAPTACIÓN, inofensiva):** con olor nivel 3+, rara vez (1-2 % por comprobación de 10 s; máx. 2 por ciclo; 15 min entre una y otra; 2 min de calma tras un regreso; nunca en combate, con hostiles a 16 bloques ni con menos de 4 corazones) el mundo "contiene el aliento" 5 s: las criaturas cercanas (24 bloques, no jugadores) quedan quietas (Lentitud 10), se oye un latido grave y brazos de sombra suben desde el borde inferior hacia el pecho y se retiran. **No hace daño, no quita el control, no mata.** El castigo real del canon (aplastar el corazón) NO se implementa: espera tu decisión sobre el tabú.
- **Visual:** `witch_hand.png` (generado con `tools/generar_mano_bruja.py`; forma interpretada, no es dibujo oficial), entrada y salida lentas (35 ticks cada una), opacidad máx. 60 % (la regla del 16 % era de la sombra de borde), respeta `/zerosombra` (0 = no se ve) y se oculta en combate, cinemáticas, poca vida, bajo el agua, etc. Sin parpadeos ni destellos. **Sin validar en Minecraft**: comodidad y aspecto del dibujo pendientes de tu prueba.
- **Código:** `witch/PresenceModel` (puro, `PresenceSim` 13/13), `witch/PresencePayload`, `WitchService.handRises`, `WitchClient.renderHand`. Prueba manual: `/zerowitch hand` (un jugador/LAN).

## Ampliación (2026-12-12): la sombra de la Bruja, con presencia visible
Criterio aclarado: canon + adaptaciones que den vida y parecido a Re:Zero. Se añade una **silueta de sombra** (entidad `ShadowFigure`, ADAPTACIÓN inspirada en la sombra negra de la Bruja de la Envidia; no es canon ni dibujo oficial) que **solo ve y oye el jugador al que sigue el olor**: el cliente de los demás no la dibuja ni oye sus sonidos. No ataca, no recibe daño, no se guarda (un reinicio o Return by Death no dejan nada) y `Rewind` la ignora. Modelo propio: alta, delgada, brazos largos, cabeza ladeada, sin rostro; textura casi negra con un brillo emisivo muy tenue para distinguirla de noche.
Tres comportamientos, disparados por el director de eventos (M4: mismo presupuesto, enfriamientos, rastro y reversibilidad):
| Suceso | Cuándo | Qué hace |
|---|---|---|
| `SHADOW_CROSSING` | olor 3+ (x1,5 de noche), enfr. 25 min | A ~38 bloques al frente, corre de lado a lado de tu campo visual (~4 s, 7,6 b/s), con pasos sordos direccionales, y desaparece |
| `DISTANT_SILHOUETTE` | olor 3+, enfr. 45 min | Se queda quieta a 55-75 bloques mirándote; desaparece si la miras ~1,3 s o te acercas a <30 |
| `VANISHING_PRESENCE` | olor 4, solo de noche, enfr. 100 min | Aparece fuera de tu vista a ~22 bloques (antes, un soplo de aire "contenido"); desaparece en cuanto la miras, con un golpe grave |
Uno a la vez por jugador. Sonidos originales nuevos (`witch/shadow_step`, `shadow_gone`, `shadow_hush`, sintetizados en `tools/audio/gen_witch_audio.py`) solo se envían al dueño. `/zeroevento fire shadow_crossing|distant_silhouette|vanishing_presence` para probarlas (un jugador/LAN).
Código: `witch/ShadowFigure`, `witch/WitchEntities`, `client/witch/ShadowFigureModel|Renderer`, `WorldEventBook` (+3 tipos), `WorldEventService.spawnShadow`; `WorldEventSim` 39/39. **Sin validar en Minecraft**: aspecto de la silueta, ritmo y comodidad quedan para tu prueba; si se ve chafa, se rehace el modelo.
