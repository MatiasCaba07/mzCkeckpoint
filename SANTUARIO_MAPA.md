# SANTUARIO_MAPA.md: sala del colgante en el Santuario real (Etapa 2B parcial, 2026-12-05)

**Estado: código escrito y geometría verificada contra los bloques del mapa; NO compilado ni probado en Minecraft.**

## Sala (leída del mapa, no supuesta)
Habitación de 16x16: interior X -492..-477, Z -1154..-1139, suelo Y80, techo ~Y89. Dos pasos reales de 2x3 (Z -1147/-1146):
- **ESTE (X -476)**: entrada y salida del Santuario. Siempre abierta.
- **OESTE (X -493)**: puerta de la tumba (con escalones afuera). Cerrada para cada jugador hasta que vuelve del Jardín.

## Cuadrado del colgante (igual que el de la cámara anterior)
Pisos de baldosas con anillo, eje y motas que se encienden; 4 pilares con banda de runas. X -490..-480, Z -1150..-1143, Y80..85.
Reutiliza `GardenGateService` tal cual (entra el digno con colgante, se enciende, cinemática, Jardín). `StructureService.gardenGatePos()` devuelve el ancla `-485,81,-1151` en mundos de mapa.
Al salir del Jardín el jugador aparece dentro de la sala (`GardenService.leave`).

## Puerta de la tumba, por jugador
El mundo deja el paso libre. Quien aún no volvió del Jardín recibe por paquetes un paso sellado (choca contra él) y, como respaldo, el servidor lo empuja a la sala.
`TombDoor.grant` (al salir del Jardín) la abre para ese jugador para siempre (`mzcheckpoint/tomb_door.txt`, Return by Death no lo toca). Nadie más se bloquea ni se desbloquea. Creativo y espectador la atraviesan.

## Migración 2 (una vez por mundo)
Construye el cuadrado. Cambia solo 528 celdas (todas dentro de la sala; reemplaza 5 bloques de liquen y el aire). Respaldo previo en `mzcheckpoint/backup_migracion2.txt` (`x y z SNBT`).

## Pendiente
Reemplazar el Santuario antiguo y el pueblo, árbol, barrera, limpieza, Mabeasts, Culto. Hay que confirmar en el juego que la tumba está al oeste (se dedujo de lo que dijiste) y que el sellado se ve bien.
APIs sin verificar: `ServerPlayer#connection`, `ClientboundBlockUpdatePacket(BlockPos, BlockState)`, `NbtUtils#writeBlockState`, `ServerLevel#getChunk(int,int)`.
