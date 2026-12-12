# M6 — Audio global (parte 1: la presencia de la Bruja)

Estado: **escrito; compilación en CI; NO escuchado ni probado en Minecraft** (lo que suena y cómo equilibra es juicio tuyo). `WitchAudioSim` 12/12.

## Auditoría breve
Existían: voces de Echidna (`echidna/`, otra instancia), cinemáticas (`cine/`), ballena (`whale/`) y mabestias (`mabeast/`, sintetizados desde cero en `tools/audio/`). No había **ninguna capa de ambiente ligada al olor** ni latido propio (la mano usaba el latido del Warden de vanilla).

## Recursos nuevos (originales, sintetizados con `tools/audio/gen_witch_audio.py`, sin muestras ni audio de terceros)
| Archivo | Qué es |
|---|---|
| `sounds/witch/presence_low.ogg` | 24 s, bucle periódico: batido de sub-graves (40 Hz, 0,25 Hz de batido), armónicos y una "respiración" de ruido filtrado cada 8 s |
| `sounds/witch/presence_high.ogg` | 24 s, bucle periódico: coro fantasmal (voces desafinadas con formantes, intervalo menor La-Do, más un La grave) |
| `sounds/witch/heartbeat.ogg` | 5,6 s: cuatro latidos que se espacian y debilitan (la mano de la Envidia) |
Declarados en `sounds.json` (solo se **añaden** 3 entradas al final).

## Comportamiento (ADAPTACIÓN, no canon: la identidad sonora del olor)
- Dos capas bajas en categoría AMBIENTE (respeta el volumen del jugador), no posicionales: zumbido grave desde olor ~300 (máx. 0,5) y coro desde ~650 (máx. 0,32). Entran en ~14-20 s y salen en ~1 s.
- **Silencios intencionales:** con olor >= 700, en ~60 % de las épocas de 3 minutos, una ventana de 12-20 s de silencio total (determinista, distinta por jugador).
- Silencio también en combate, cinemáticas, Jardín de Echidna, espectador/muerte y mientras sube la mano (queda el latido).
- Solo usa el olor de ese jugador (multijugador sin cruces). `/zerosonido <0-100|off>` lo regula (clave `witchAudio` en `config/mzcheckpoint-client.properties`); no afecta al sistema del olor.
- No hay "música" que se repita siempre igual: el mezclador depende del olor y de las ventanas de silencio.

## Código
`witch/WitchSounds`, `witch/WitchAudioMix` (puro), `client/witch/WitchAudio`, cambios en `WitchClient` y `WitchService.handRises` (latido propio).

## Pendiente de M6 (siguiente)
Ambiente del bosque según estado del mundo, sonidos de manifestaciones (sombra que cruza, M2 ampliado), transiciones al cambiar de nivel, equilibrio de volúmenes entre mabestias. Cuando exista un puente con el mezclador de las cinemáticas, coordinar con esa instancia.
