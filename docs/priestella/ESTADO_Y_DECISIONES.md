# Priestella: estado y decisiones (12 de diciembre de 2026)

**Nota (29-dic-2026):** esta lista es del 12-dic. Después se implementó la ciudad completa (`informe-ciudad.md`), aunque abajo figure como no autorizada; falta confirmar esa decisión.

Este archivo manda sobre `diseno.md` si hay contradicciones. Resume qué está decidido, qué falta y qué no se pudo hacer.

## Decidido por el usuario
- Escala: radio interior de 800 bloques (diámetro 1.600) como objetivo de diseño. Condicionada a que el prototipo demuestre rendimiento, generación y almacenamiento viables. Si no, se presentan alternativas con cifras; no se reduce sin aprobación.
- Orientación: puerta principal al ESTE. Distritos en sentido horario desde la puerta: 1.º SE, 2.º SO, 3.º NO, 4.º NE. La torre de la puerta es la del 1.er distrito. La Compañía Muse queda sobre el eje sur.
- Solo en mundos nuevos con el preset `rezero_map`. No en el mundo base copiado del mapa original.
- Sin NPC, criaturas ni entidades ambientales.
- Ciudad intacta, anterior a la batalla.
- Prioridades: máxima fidelidad a Re:Zero, canales navegables en barco, puentes, esclusas, muelles, calles conectadas, interiores explorables, distritos con identidad propia, protección absoluta de lo existente.
- Prototipo AUTORIZADO (sección 16 de `diseno.md`). La ciudad completa NO está autorizada hasta aprobar el diseño definitivo tras el prototipo.

## Pendiente
- Equipo de referencia para medir FPS (CPU, GPU, RAM): sin dato.
- Mecanismo del agua turquesa solo en Priestella: sin diseñar (la fuente de biomas actual no cambia nada).
- Margen de exclusión alrededor del punto de encuentro de la ballena (`LifausService.centre()`, arena de 130): sin fijar.
- Confirmar con una prueba que la generación de chunks no llena `BlockJournal`.
- Cotas finales (lago Y=62, centro Y=49) según el nivel del mar real del mundo de pruebas.
- Mecanismo de esclusas: probar dos opciones en la etapa P5.

## Lo que no se pudo hacer (y por qué)
- No se pudo escribir en el repositorio desde el chat de diseño: el conector tenía solo lectura (error 403). La rama `priestella` la creó el usuario con GitHub Desktop; existe en GitHub.
- No se compiló ni se ejecutó Minecraft. Ninguna cifra de rendimiento está medida; todas son estimaciones.
- Sin acceso a fotogramas del anime salvo las 2 capturas de `referencias/`. Faltan capturas de: Posada Pluma de Agua, Ayuntamiento, torres de control, plaza del concierto de Liliana, Compañía Muse, tercer distrito.

## Cuidado
- Otras sesiones hacen commits en `feature/worldgen-regiones` (su cabeza cambió durante la inspección). No tocar esa rama.
- Reglas del proyecto en `CLAUDE.md`: español, respuestas breves, sin inventar coordenadas, sin sobrescribir chunks existentes, generación retroactiva fuera de alcance.
